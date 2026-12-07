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

    /** Mesure MQTT reliée à ce compteur (runHours, cycles, temperature), ADR 0012. */
    @Column(name = "telemetry_key", length = 32)
    private String telemetryKey;

    /** Seuils d'alerte d'une jauge (ADR 0011). */
    @Column(name = "alert_low", precision = 14, scale = 3)
    private BigDecimal alertLow;

    @Column(name = "alert_high", precision = 14, scale = 3)
    private BigDecimal alertHigh;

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

    /**
     * Valeur reçue par télémétrie, sans relevé persisté (ADR 0012) : un incrément de COUNTER
     * s'applique toujours (même arrivé en retard), une valeur de jauge seulement si elle est la plus
     * récente ; l'heure du dernier relevé n'avance jamais à rebours.
     */
    public void applyTelemetry(BigDecimal value, Instant at) {
        boolean latest = lastReadingAt == null || !at.isBefore(lastReadingAt);
        if (kind == MeterKind.COUNTER || latest) {
            this.currentValue = value;
        }
        if (latest) {
            this.lastReadingAt = at;
        }
    }
}
