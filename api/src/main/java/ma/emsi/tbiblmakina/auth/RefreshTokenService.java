package ma.emsi.tbiblmakina.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.auth.RefreshToken.RevokedReason;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.security.AuthMethod;
import ma.emsi.tbiblmakina.security.PinProperties;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.security.SecurityProperties;
import ma.emsi.tbiblmakina.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cycle de vie des refresh tokens : émission, rotation à chaque usage, détection de
 * réutilisation (un jeton déjà tourné présenté à nouveau révoque toute la famille),
 * révocation (déconnexion, mobile perdu, compte désactivé).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final SecurityProperties properties;
    private final PinProperties pinProperties;
    private final AuditService auditService;
    private final Clock clock;

    public IssuedRefreshToken issue(User user, ClientType clientType, UUID familyId, String deviceLabel, String ip) {
        return issue(user, clientType, AuthMethod.PASSWORD, familyId, deviceLabel, ip);
    }

    public IssuedRefreshToken issue(User user, ClientType clientType, AuthMethod authMethod, UUID familyId,
            String deviceLabel, String ip) {
        String raw = newRawToken();
        Instant expiresAt = clock.instant().plus(ttl(clientType, authMethod));
        RefreshToken token = repository.save(new RefreshToken(
                user, hash(raw), familyId, clientType, authMethod, expiresAt, truncate(deviceLabel, 200), ip));
        return new IssuedRefreshToken(raw, expiresAt, token);
    }

    /** Échange un refresh token valide contre un nouveau (même famille, même type de client). */
    @Transactional(noRollbackFor = ApiException.class)
    public Rotation rotate(String rawToken, String ip) {
        Instant now = clock.instant();
        RefreshToken current = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> unauthorized(ErrorCodes.REFRESH_TOKEN_INVALID, "Invalid refresh token"));

        if (current.isRevoked()) {
            if (current.getRevokedReason() == RevokedReason.ROTATED) {
                int revoked = repository.revokeFamily(current.getFamilyId(), now, RevokedReason.REUSE_DETECTED);
                log.warn("Refresh token reuse detected for user {} (family {}, {} tokens revoked)",
                        current.getUser().getId(), current.getFamilyId(), revoked);
                auditService.record("User", current.getUser().getId(), AuditAction.SESSIONS_REVOKED,
                        current.getUser().getId(), Map.of("reason", RevokedReason.REUSE_DETECTED.name()), ip);
                throw unauthorized(ErrorCodes.REFRESH_TOKEN_REUSED, "Refresh token reuse detected");
            }
            throw unauthorized(ErrorCodes.REFRESH_TOKEN_INVALID, "Refresh token revoked");
        }
        if (current.isExpired(now)) {
            throw unauthorized(ErrorCodes.REFRESH_TOKEN_EXPIRED, "Refresh token expired");
        }
        User user = current.getUser();
        if (!user.isActive() || user.isDeleted()) {
            current.revoke(now, RevokedReason.USER_DISABLED);
            throw unauthorized(ErrorCodes.ACCOUNT_DISABLED, "Account disabled");
        }

        if (current.getAuthMethod() == AuthMethod.PIN && !(user.hasPin() && user.hasRole(RoleCode.OPERATOR))) {
            // PIN retiré ou rôle OPERATOR perdu depuis la connexion : la session portail prend fin.
            current.revoke(now, RevokedReason.ADMIN_REVOKED);
            throw unauthorized(ErrorCodes.REFRESH_TOKEN_INVALID, "PIN session no longer allowed");
        }

        IssuedRefreshToken next = issue(user, current.getClientType(), current.getAuthMethod(),
                current.getFamilyId(), current.getDeviceLabel(), ip);
        current.rotateTo(next.entity(), now);
        return new Rotation(user, next);
    }

    /** Déconnexion : révoque le jeton présenté (sans erreur s'il est inconnu ou déjà révoqué). */
    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> token.revoke(clock.instant(), RevokedReason.LOGOUT));
    }

    @Transactional
    public int revokeAll(UUID userId, RevokedReason reason) {
        return repository.revokeAllForUser(userId, clock.instant(), reason);
    }

    /** Révoque uniquement les sessions d'une méthode (ex. PIN réinitialisé, ADR 0008). */
    @Transactional
    public int revokeAll(UUID userId, AuthMethod method, RevokedReason reason) {
        return repository.revokeAllForUserAndMethod(userId, method, clock.instant(), reason);
    }

    public Duration ttl(ClientType clientType) {
        return clientType == ClientType.MOBILE ? properties.refresh().mobileTtl() : properties.refresh().webTtl();
    }

    /** Une session PIN (portail opérateur) dure {@code app.security.pin.session-ttl}, quel que soit le client. */
    public Duration ttl(ClientType clientType, AuthMethod authMethod) {
        return authMethod == AuthMethod.PIN ? pinProperties.sessionTtl() : ttl(clientType);
    }

    static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String newRawToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private static ApiException unauthorized(String code, String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, code, message);
    }

    public record IssuedRefreshToken(String rawValue, Instant expiresAt, RefreshToken entity) {
    }

    public record Rotation(User user, IssuedRefreshToken refreshToken) {
    }
}
