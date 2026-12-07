package ma.emsi.tbiblmakina.alert;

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
 * Alerte de seuil d'une jauge (ADR 0011) : au plus une ouverte par compteur et par sens ; tant que
 * la mesure reste hors seuil, l'alerte existante est mise à jour (pic, dernière valeur).
 */
@Entity
@Table(name = "alerts")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Alert extends BaseEntity {

    @Column(name = "equipment_id", nullable = false, updatable = false)
    private UUID equipmentId;

    @Column(name = "meter_id", nullable = false, updatable = false)
    private UUID meterId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15, updatable = false)
    private AlertType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private AlertStatus status = AlertStatus.NEW;

    @Column(nullable = false, precision = 14, scale = 3, updatable = false)
    private BigDecimal threshold;

    @Column(name = "trigger_value", nullable = false, precision = 14, scale = 3, updatable = false)
    private BigDecimal triggerValue;

    @Column(name = "peak_value", nullable = false, precision = 14, scale = 3)
    private BigDecimal peakValue;

    @Column(name = "last_value", nullable = false, precision = 14, scale = 3)
    private BigDecimal lastValue;

    @Column(name = "raised_at", nullable = false, updatable = false)
    private Instant raisedAt;

    @Column(name = "last_value_at", nullable = false)
    private Instant lastValueAt;

    @Column(name = "acknowledged_by")
    private UUID acknowledgedBy;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Setter
    @Column(name = "work_request_id")
    private UUID workRequestId;

    @Setter
    @Column(name = "raised_reading_id")
    private UUID raisedReadingId;

    @Column(name = "resolved_reading_id")
    private UUID resolvedReadingId;

    public Alert(UUID equipmentId, UUID meterId, AlertType type, BigDecimal threshold, BigDecimal value, Instant at) {
        this.equipmentId = equipmentId;
        this.meterId = meterId;
        this.type = type;
        this.threshold = threshold;
        this.triggerValue = value;
        this.peakValue = value;
        this.lastValue = value;
        this.raisedAt = at;
        this.lastValueAt = at;
    }

    /** Nouvelle mesure pendant que l'alerte est ouverte (hors seuil ou non). */
    public void observe(BigDecimal value, Instant at, boolean breached) {
        if (at.isBefore(lastValueAt)) {
            return; // message arrivé en retard : la dernière valeur reste la plus récente
        }
        lastValue = value;
        lastValueAt = at;
        if (breached && (type == AlertType.THRESHOLD_HIGH ? value.compareTo(peakValue) > 0
                : value.compareTo(peakValue) < 0)) {
            peakValue = value;
        }
    }

    /** La valeur est revenue dans les seuils, hystérésis comprise. */
    public boolean recovered(BigDecimal value, BigDecimal hysteresis) {
        return type == AlertType.THRESHOLD_HIGH ? value.compareTo(threshold.subtract(hysteresis)) <= 0
                : value.compareTo(threshold.add(hysteresis)) >= 0;
    }

    public void acknowledge(UUID by, Instant at) {
        this.status = AlertStatus.ACKNOWLEDGED;
        this.acknowledgedBy = by;
        this.acknowledgedAt = at;
    }

    public void resolve(Instant at, UUID readingId) {
        this.status = AlertStatus.RESOLVED;
        this.resolvedAt = at;
        this.resolvedReadingId = readingId;
    }
}
