package ma.emsi.tbiblmakina.intervention.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/**
 * Temps passé par un technicien sur un OT (EF-15, EF-16 ; base du MTTR et du coût de main-d'œuvre).
 * {@code finishedAt} nul = chronomètre en cours. Ajout seul (§7.1) : un temps n'est jamais supprimé.
 */
@Entity
@Table(name = "work_order_labor")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkOrderLabor extends BaseEntity {

    @Column(name = "work_order_id", nullable = false, updatable = false)
    private UUID workOrderId;

    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    /** Taux horaire du technicien au moment de la saisie (coût figé). */
    @Column(name = "hourly_rate", precision = 12, scale = 2, updatable = false)
    private BigDecimal hourlyRate;

    @Column(columnDefinition = "text")
    private String notes;

    public WorkOrderLabor(UUID workOrderId, UUID technicianId, Instant startedAt, Instant finishedAt,
            BigDecimal hourlyRate, String notes) {
        this.workOrderId = workOrderId;
        this.technicianId = technicianId;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.hourlyRate = hourlyRate;
        this.notes = notes;
    }

    public boolean isRunning() {
        return finishedAt == null;
    }

    void stop(Instant at) {
        this.finishedAt = at;
    }

    public long minutes() {
        return finishedAt == null ? 0 : Duration.between(startedAt, finishedAt).toMinutes();
    }
}
