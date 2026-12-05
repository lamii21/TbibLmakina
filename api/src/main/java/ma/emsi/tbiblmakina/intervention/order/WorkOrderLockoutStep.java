package ma.emsi.tbiblmakina.intervention.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** Étape de consignation copiée sur l'OT (EI-07) : libellé figé, cochée par un technicien. */
@Entity
@Table(name = "work_order_lockout_steps")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkOrderLockoutStep extends BaseEntity {

    @Column(name = "work_order_id", nullable = false, updatable = false)
    private UUID workOrderId;

    @Column(name = "item_id", updatable = false)
    private UUID itemId;

    @Column(nullable = false, updatable = false)
    private int position;

    @Column(name = "label_fr", nullable = false, length = 300, updatable = false)
    private String labelFr;

    @Column(name = "label_ar", length = 300, updatable = false)
    private String labelAr;

    @Column(name = "checked_by")
    private UUID checkedBy;

    @Column(name = "checked_at")
    private Instant checkedAt;

    public WorkOrderLockoutStep(UUID workOrderId, UUID itemId, int position, String labelFr, String labelAr) {
        this.workOrderId = workOrderId;
        this.itemId = itemId;
        this.position = position;
        this.labelFr = labelFr;
        this.labelAr = labelAr;
    }

    public boolean isChecked() {
        return checkedAt != null;
    }

    void check(UUID by, Instant at) {
        this.checkedBy = by;
        this.checkedAt = at;
    }

    void uncheck() {
        this.checkedBy = null;
        this.checkedAt = null;
    }
}
