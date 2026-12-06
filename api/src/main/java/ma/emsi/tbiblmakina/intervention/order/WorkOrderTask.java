package ma.emsi.tbiblmakina.intervention.order;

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
 * Étape de gamme d'un OT (EF-23), copiée depuis le plan préventif à la génération : modifier le
 * plan ensuite ne change pas les OT déjà générés.
 */
@Entity
@Table(name = "work_order_tasks")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkOrderTask extends BaseEntity {

    @Column(name = "work_order_id", nullable = false, updatable = false)
    private UUID workOrderId;

    @Column(name = "plan_task_id", updatable = false)
    private UUID planTaskId;

    @Column(nullable = false, updatable = false)
    private int position;

    @Column(nullable = false, length = 300, updatable = false)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 10, updatable = false)
    private TaskType taskType;

    @Column(length = 16, updatable = false)
    private String unit;

    @Column(name = "min_value", precision = 14, scale = 3, updatable = false)
    private BigDecimal minValue;

    @Column(name = "max_value", precision = 14, scale = 3, updatable = false)
    private BigDecimal maxValue;

    @Column(name = "measured_value", precision = 14, scale = 3)
    private BigDecimal measuredValue;

    @Column(name = "out_of_range", nullable = false)
    private boolean outOfRange;

    @Column(nullable = false)
    private boolean done;

    @Column(name = "done_by")
    private UUID doneBy;

    @Column(name = "done_at")
    private Instant doneAt;

    @Setter
    @Column(columnDefinition = "text")
    private String comment;

    @Column(name = "photo_attachment_id")
    private UUID photoAttachmentId;

    @Setter
    @Column(name = "work_request_id")
    private UUID workRequestId;

    public WorkOrderTask(UUID workOrderId, UUID planTaskId, int position, String label, TaskType taskType, String unit,
            BigDecimal minValue, BigDecimal maxValue) {
        this.workOrderId = workOrderId;
        this.planTaskId = planTaskId;
        this.position = position;
        this.label = label;
        this.taskType = taskType;
        boolean measure = taskType == TaskType.MEASURE;
        this.unit = measure ? unit : null;
        this.minValue = measure ? minValue : null;
        this.maxValue = measure ? maxValue : null;
    }

    /** Case cochée ou décochée (étape CHECK). */
    public void check(boolean checked, UUID by, Instant at) {
        markDone(checked, by, at);
    }

    /** Valeur mesurée (étape MEASURE) : nulle = effacée ; hors seuil signalée. */
    public void measure(BigDecimal value, UUID by, Instant at) {
        this.measuredValue = value;
        this.outOfRange = isOutOfRange(value, minValue, maxValue);
        markDone(value != null, by, at);
    }

    /** Photo de l'étape (PHOTO) : l'étape est faite dès qu'une photo est jointe. */
    public void attachPhoto(UUID attachmentId, UUID by, Instant at) {
        this.photoAttachmentId = attachmentId;
        markDone(true, by, at);
    }

    public static boolean isOutOfRange(BigDecimal value, BigDecimal min, BigDecimal max) {
        return value != null && ((min != null && value.compareTo(min) < 0) || (max != null && value.compareTo(max) > 0));
    }

    private void markDone(boolean value, UUID by, Instant at) {
        if (value == done) {
            return;
        }
        this.done = value;
        this.doneBy = value ? by : null;
        this.doneAt = value ? at : null;
    }
}
