package ma.emsi.tbiblmakina.push;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** Téléphone qui reçoit les notifications push (EF-45) : jeton FCM de l'utilisateur connecté. */
@Entity
@Table(name = "push_devices")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PushDevice extends BaseEntity {

    public enum Platform { ANDROID, IOS }

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false, length = 512)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Platform platform;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    public PushDevice(UUID userId, String token, Platform platform, Instant now) {
        this.userId = userId;
        this.token = token;
        this.platform = platform;
        this.lastSeenAt = now;
    }

    void seen(Platform platform, Instant now) {
        this.platform = platform;
        this.lastSeenAt = now;
    }
}
