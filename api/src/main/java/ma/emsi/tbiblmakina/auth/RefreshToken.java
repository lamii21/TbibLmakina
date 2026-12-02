package ma.emsi.tbiblmakina.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.security.AuthMethod;
import ma.emsi.tbiblmakina.user.User;
import org.hibernate.annotations.SQLRestriction;

/** Refresh token persistant : seul son hash SHA-256 est stocké. */
@Entity
@Table(name = "refresh_tokens")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseEntity {

    public enum RevokedReason {
        ROTATED, LOGOUT, REUSE_DETECTED, ADMIN_REVOKED, USER_DISABLED
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    /** Tous les jetons issus d'une même connexion partagent la même famille. */
    @Column(name = "family_id", nullable = false)
    private UUID familyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "client_type", nullable = false, length = 10)
    private ClientType clientType;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "revoked_reason", length = 20)
    private RevokedReason revokedReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replaced_by_id")
    private RefreshToken replacedBy;

    @Column(name = "device_label", length = 200)
    private String deviceLabel;

    @Column(name = "created_ip", length = 45)
    private String createdIp;

    /** Méthode de la connexion d'origine, conservée à chaque rotation (ADR 0008). */
    @Enumerated(EnumType.STRING)
    @Column(name = "auth_method", nullable = false, length = 10)
    private AuthMethod authMethod = AuthMethod.PASSWORD;

    public RefreshToken(User user, String tokenHash, UUID familyId, ClientType clientType, Instant expiresAt,
            String deviceLabel, String createdIp) {
        this(user, tokenHash, familyId, clientType, AuthMethod.PASSWORD, expiresAt, deviceLabel, createdIp);
    }

    public RefreshToken(User user, String tokenHash, UUID familyId, ClientType clientType, AuthMethod authMethod,
            Instant expiresAt, String deviceLabel, String createdIp) {
        this.authMethod = authMethod;
        this.user = user;
        this.tokenHash = tokenHash;
        this.familyId = familyId;
        this.clientType = clientType;
        this.expiresAt = expiresAt;
        this.deviceLabel = deviceLabel;
        this.createdIp = createdIp;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public void revoke(Instant now, RevokedReason reason) {
        if (revokedAt == null) {
            revokedAt = now;
            revokedReason = reason;
        }
    }

    public void rotateTo(RefreshToken successor, Instant now) {
        revoke(now, RevokedReason.ROTATED);
        replacedBy = successor;
    }
}
