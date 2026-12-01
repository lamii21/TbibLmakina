package ma.emsi.tbiblmakina.meter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/**
 * Compteur d'un équipement (EF-06). {@code currentValue} et {@code lastReadingAt} reflètent le
 * relevé le plus récent par date de relevé (et non par date de saisie).
 */
@Entity
@Table(name = "meters")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Meter extends BaseEntity {

    @Column(name = "equipment_id", nullable = false, updatable = false)
    private UUID equipmentId;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MeterKind kind;

    @Column(nullable = false, length = 16)
    private String unit;

    @Setter(AccessLevel.NONE)
    @Column(name = "current_value", precision = 14, scale = 3)
    private BigDecimal currentValue;

    @Setter(AccessLevel.NONE)
    @Column(name = "last_reading_at")
    private Instant lastReadingAt;

    public Meter(UUID equipmentId, String name, MeterKind kind, String unit) {
        this.equipmentId = equipmentId;
        this.name = name;
        this.kind = kind;
        this.unit = unit;
    }

    /** Applique un relevé : la valeur courante ne change que s'il est le plus récent. */
    public void applyReading(BigDecimal value, Instant readAt) {
        if (lastReadingAt == null || !readAt.isBefore(lastReadingAt)) {
            this.currentValue = value;
            this.lastReadingAt = readAt;
        }
    }
}
