package ma.emsi.tbiblmakina.intervention.order;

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

/** Historique des statuts d'un OT (EF-14) : qui, quand, ancien et nouveau statut, commentaire. */
@Entity
@Table(name = "work_order_status_history")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkOrderStatusChange extends BaseEntity {

    @Column(name = "work_order_id", nullable = false, updatable = false)
    private UUID workOrderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 15, updatable = false)
    private WorkOrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 15, updatable = false)
    private WorkOrderStatus toStatus;

    /** Nul pour un changement fait par le système (génération préventive, ADR 0010). */
    @Column(name = "changed_by", updatable = false)
    private UUID changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(columnDefinition = "text", updatable = false)
    private String comment;

    /**
     * Version de l'OT sur laquelle la transition a été faite (V16). Une transition qui recule faite sur une version
     * au moins égale à la version de base du mobile est un retour en arrière que le mobile n'a pas vu (ADR 0015).
     */
    @Column(name = "work_order_version", updatable = false)
    private Long workOrderVersion;

    public WorkOrderStatusChange(UUID workOrderId, WorkOrderStatus fromStatus, WorkOrderStatus toStatus,
            UUID changedBy, Instant changedAt, String comment, Long workOrderVersion) {
        this.workOrderVersion = workOrderVersion;
        this.workOrderId = workOrderId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
        this.comment = comment;
    }
}
