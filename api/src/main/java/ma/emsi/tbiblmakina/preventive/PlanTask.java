package ma.emsi.tbiblmakina.preventive;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.intervention.order.TaskType;
import org.hibernate.annotations.SQLRestriction;

/** Étape ordonnée de la gamme opératoire d'un plan (EF-23), copiée dans l'OT à la génération. */
@Entity
@Table(name = "plan_tasks")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlanTask extends BaseEntity {

    @Setter(AccessLevel.NONE)
    @Column(name = "plan_id", nullable = false, updatable = false)
    private UUID planId;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 300)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 10)
    private TaskType taskType = TaskType.CHECK;

    @Column(length = 16)
    private String unit;

    @Column(name = "min_value", precision = 14, scale = 3)
    private BigDecimal minValue;

    @Column(name = "max_value", precision = 14, scale = 3)
    private BigDecimal maxValue;

    public PlanTask(UUID planId, int position, String label, TaskType taskType) {
        this.planId = planId;
        this.position = position;
        this.label = label;
        this.taskType = taskType;
    }
}
