package ma.emsi.tbiblmakina.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.security.AuthMethod;
import ma.emsi.tbiblmakina.security.JwtTokenService;
import ma.emsi.tbiblmakina.security.JwtTokenService.AccessToken;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.security.SecurityProperties;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final SecurityProperties properties;
    private final AuditService auditService;
    private final PinLoginThrottle pinLoginThrottle;
    private final Clock clock;

    /** Hash factice : un e-mail inconnu coûte le même temps qu'un mauvais mot de passe. */
    private volatile String dummyHash;

    /**
     * noRollbackFor : le compteur d'échecs et la trace d'audit doivent être enregistrés
     * même quand la connexion est refusée.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult login(String email, String password, ClientType clientType, String deviceLabel, String ip) {
        Instant now = clock.instant();
        User user = userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);

        if (user == null) {
            passwordEncoder.matches(password, dummyHash());
            auditService.record("User", null, AuditAction.LOGIN_FAILED, null, Map.of("reason", "UNKNOWN_EMAIL"), ip);
            throw invalidCredentials();
        }
        if (user.isLocked(now)) {
            throw new ApiException(HttpStatus.LOCKED, ErrorCodes.ACCOUNT_LOCKED,
                    "Account temporarily locked after too many failed attempts",
                    Map.of("lockedUntil", user.getLockedUntil()));
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            user.registerFailedLogin(now, properties.lockout().maxAttempts(), properties.lockout().duration());
            auditService.record("User", user.getId(), AuditAction.LOGIN_FAILED, user.getId(),
                    Map.of("reason", "BAD_PASSWORD"), ip);
            throw invalidCredentials();
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCodes.ACCOUNT_DISABLED, "Account disabled");
        }

        user.registerSuccessfulLogin(now);
        AccessToken accessToken = jwtTokenService.issue(user.getId(), user.getEmail(), user.roleCodes());
        RefreshTokenService.IssuedRefreshToken refreshToken =
                refreshTokenService.issue(user, clientType, UuidV7.generate(), deviceLabel, ip);
        auditService.record("User", user.getId(), AuditAction.LOGIN, user.getId(),
                Map.of("client", clientType.name()), ip);
        return new AuthResult(accessToken, refreshToken, refreshTokenService.ttl(clientType, AuthMethod.PASSWORD));
    }

    /**
     * Connexion au portail opérateur par matricule + PIN (EF-10, ADR 0008).
     *
     * <p>Même réponse (401 {@code INVALID_CREDENTIALS}) que le matricule existe ou non, qu'il ait un
     * PIN ou non ; même coût de calcul (hash factice) ; même verrouillage au 5e échec (compteur en
     * base pour un vrai compte, en mémoire sinon). Chaque échec compte aussi pour l'adresse IP.
     * Le jeton obtenu ne porte que le rôle OPERATOR.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult pinLogin(String employeeNumber, String pin, ClientType clientType, String deviceLabel,
            String ip) {
        pinLoginThrottle.checkIp(ip);
        Instant now = clock.instant();
        String normalized = employeeNumber.trim();
        User user = userRepository.findByEmployeeNumberIgnoreCase(normalized)
                .filter(u -> u.hasPin() && u.hasRole(RoleCode.OPERATOR))
                .orElse(null);

        if (user == null) {
            pinLoginThrottle.recordIpFailure(ip);
            Optional<Instant> phantomLock = pinLoginThrottle.phantomLockedUntil(normalized);
            if (phantomLock.isPresent()) {
                throw locked(phantomLock.get());
            }
            passwordEncoder.matches(pin, dummyHash());
            pinLoginThrottle.registerPhantomFailure(normalized);
            auditService.record("User", null, AuditAction.LOGIN_FAILED, null,
                    Map.of("method", "PIN", "reason", "UNKNOWN_EMPLOYEE_NUMBER"), ip);
            throw invalidPinCredentials();
        }
        if (user.isPinLocked(now)) {
            pinLoginThrottle.recordIpFailure(ip);
            throw locked(user.getPinLockedUntil());
        }
        if (!passwordEncoder.matches(pin, user.getPinHash())) {
            pinLoginThrottle.recordIpFailure(ip);
            user.registerFailedPin(now, properties.lockout().maxAttempts(), properties.lockout().duration());
            auditService.record("User", user.getId(), AuditAction.LOGIN_FAILED, user.getId(),
                    Map.of("method", "PIN", "reason", "BAD_PIN"), ip);
            throw invalidPinCredentials();
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCodes.ACCOUNT_DISABLED, "Account disabled");
        }

        user.registerSuccessfulPinLogin(now);
        AccessToken accessToken = jwtTokenService.issue(user.getId(), user.getEmail(), user.roleCodes(),
                AuthMethod.PIN);
        RefreshTokenService.IssuedRefreshToken refreshToken =
                refreshTokenService.issue(user, clientType, AuthMethod.PIN, UuidV7.generate(), deviceLabel, ip);
        auditService.record("User", user.getId(), AuditAction.LOGIN, user.getId(),
                Map.of("method", "PIN", "client", clientType.name()), ip);
        return new AuthResult(accessToken, refreshToken, refreshTokenService.ttl(clientType, AuthMethod.PIN));
    }

    /** La rotation conserve la méthode d'origine : une session PIN reste limitée à OPERATOR. */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult refresh(String rawRefreshToken, String ip) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(rawRefreshToken, ip);
        User user = rotation.user();
        RefreshToken next = rotation.refreshToken().entity();
        AccessToken accessToken = jwtTokenService.issue(user.getId(), user.getEmail(), user.roleCodes(),
                next.getAuthMethod());
        return new AuthResult(accessToken, rotation.refreshToken(),
                refreshTokenService.ttl(next.getClientType(), next.getAuthMethod()));
    }

    @Transactional
    public void logout(String rawRefreshToken, UUID actorId, String ip) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenService.revoke(rawRefreshToken);
        }
        if (actorId != null) {
            auditService.record("User", actorId, AuditAction.LOGOUT, actorId, Map.of(), ip);
        }
    }

    private String dummyHash() {
        if (dummyHash == null) {
            dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
        }
        return dummyHash;
    }

    private static ApiException invalidPinCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, ErrorCodes.INVALID_CREDENTIALS,
                "Invalid employee number or PIN");
    }

    private static ApiException locked(Instant until) {
        return new ApiException(HttpStatus.LOCKED, ErrorCodes.ACCOUNT_LOCKED,
                "Account temporarily locked after too many failed attempts", Map.of("lockedUntil", until));
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, ErrorCodes.INVALID_CREDENTIALS, "Invalid email or password");
    }

    public record AuthResult(AccessToken accessToken, RefreshTokenService.IssuedRefreshToken refreshToken,
            Duration refreshTokenTtl) {
    }
}
