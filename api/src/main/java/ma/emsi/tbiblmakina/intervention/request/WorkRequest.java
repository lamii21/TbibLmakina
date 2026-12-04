package ma.emsi.tbiblmakina.intervention.request;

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
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.intervention.Priority;
import org.hibernate.annotations.SQLRestriction;

/**
 * Demande d'intervention (EF-10, EF-11) : signalement d'une panne par un opérateur (scan QR,
 * photo, urgence, machine à l'arrêt ou non). Le responsable l'accepte, la rejette avec motif ou
 * la transforme en OT (au plus un OT par DI).
 */
@Entity
@Table(name = "work_requests")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkRequest extends BaseEntity {

    @Column(nullable = false, length = 20, updatable = false)
    private String number;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false, updatable = false)
    private Equipment equipment;

    @Column(name = "requested_by", nullable = false, updatable = false)
    private UUID requestedBy;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority urgency;

    @Column(name = "equipment_stopped", nullable = false, updatable = false)
    private boolean equipmentStopped;

    /** Constat de la panne ; début de l'arrêt si la machine est arrêtée (ADR 0009). */
    @Column(name = "observed_at", nullable = false, updatable = false)
    private Instant observedAt;

    @Column(name = "symptom_code_id")
    private UUID symptomCodeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private WorkRequestSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private WorkRequestStatus status = WorkRequestStatus.NEW;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason", columnDefinition = "text")
    private String rejectionReason;

    public WorkRequest(String number, Equipment equipment, UUID requestedBy, String description, Priority urgency,
            boolean equipmentStopped, Instant observedAt, UUID symptomCodeId, WorkRequestSource source) {
        this.number = number;
        this.equipment = equipment;
        this.requestedBy = requestedBy;
        this.description = description;
        this.urgency = urgency;
        this.equipmentStopped = equipmentStopped;
        this.observedAt = observedAt;
        this.symptomCodeId = symptomCodeId;
        this.source = source;
    }

    void accept(UUID by, Instant at) {
        review(WorkRequestStatus.ACCEPTED, by, at);
    }

    void reject(UUID by, Instant at, String reason) {
        review(WorkRequestStatus.REJECTED, by, at);
        this.rejectionReason = reason;
    }

    void convert(UUID by, Instant at) {
        review(WorkRequestStatus.CONVERTED, by, at);
    }

    private void review(WorkRequestStatus newStatus, UUID by, Instant at) {
        this.status = newStatus;
        this.reviewedBy = by;
        this.reviewedAt = at;
    }

    /** Une DI se traite tant qu'elle n'est ni rejetée ni transformée. */
    public boolean isOpen() {
        return status == WorkRequestStatus.NEW || status == WorkRequestStatus.ACCEPTED;
    }
}
