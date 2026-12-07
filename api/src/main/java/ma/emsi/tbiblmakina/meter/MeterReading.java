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
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** Relevé de compteur (ajout seul). {@code recordedBy} est nul pour un relevé IoT (acteur système). */
@Entity
@Table(name = "meter_readings")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MeterReading extends BaseEntity {

    @Column(name = "meter_id", nullable = false, updatable = false)
    private UUID meterId;

    @Column(nullable = false, precision = 14, scale = 3, updatable = false)
    private BigDecimal value;

    @Column(name = "read_at", nullable = false, updatable = false)
    private Instant readAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private ReadingSource source;

    @Column(name = "recorded_by", updatable = false)
    private UUID recordedBy;

    /** Maximum de la minute pour un relevé IoT agrégé de jauge (ADR 0012) ; nul sinon. */
    @Column(name = "max_value", precision = 14, scale = 3, updatable = false)
    private BigDecimal maxValue;

    public MeterReading(UUID meterId, BigDecimal value, Instant readAt, ReadingSource source, UUID recordedBy) {
        this.meterId = meterId;
        this.value = value;
        this.readAt = readAt;
        this.source = source;
        this.recordedBy = recordedBy;
    }

    public MeterReading(UUID meterId, BigDecimal value, BigDecimal maxValue, Instant readAt, ReadingSource source,
            UUID recordedBy) {
        this(meterId, value, readAt, source, recordedBy);
        this.maxValue = maxValue;
    }
}
