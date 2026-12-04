package ma.emsi.tbiblmakina.intervention.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** Affectation d'un technicien à un OT (EF-13). Retrait = suppression logique. */
@Entity
@Table(name = "work_order_assignments")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkOrderAssignment extends BaseEntity {

    @Column(name = "work_order_id", nullable = false, updatable = false)
    private UUID workOrderId;

    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    /** Technicien responsable de l'intervention. */
    @Setter
    @Column(nullable = false)
    private boolean lead;

    public WorkOrderAssignment(UUID workOrderId, UUID technicianId, boolean lead) {
        this.workOrderId = workOrderId;
        this.technicianId = technicianId;
        this.lead = lead;
    }
}
