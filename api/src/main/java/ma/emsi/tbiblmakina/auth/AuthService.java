package ma.emsi.tbiblmakina.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.security.JwtTokenService;
import ma.emsi.tbiblmakina.security.JwtTokenService.AccessToken;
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
        return new AuthResult(accessToken, refreshToken);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult refresh(String rawRefreshToken, String ip) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(rawRefreshToken, ip);
        User user = rotation.user();
        AccessToken accessToken = jwtTokenService.issue(user.getId(), user.getEmail(), user.roleCodes());
        return new AuthResult(accessToken, rotation.refreshToken());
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

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, ErrorCodes.INVALID_CREDENTIALS, "Invalid email or password");
    }

    public record AuthResult(AccessToken accessToken, RefreshTokenService.IssuedRefreshToken refreshToken) {
    }
}
