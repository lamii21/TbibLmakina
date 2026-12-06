package ma.emsi.tbiblmakina.intervention.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.intervention.Priority;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

/**
 * Ordre de travail (EF-12 à EF-16). Le statut ne change que par {@link WorkOrderStateMachine}
 * (via le service), jamais par un setter.
 *
 * <p>Horodatages (EF-16, ADR 0009) : {@code downtimeStart/End} = arrêt de la machine (MTBF,
 * disponibilité) ; {@code actualStart/End} = exécution de l'intervention ; le détail par technicien
 * est dans {@link WorkOrderLabor} (MTTR).
 */
@Entity
@Table(name = "work_orders")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkOrder extends BaseEntity {

    @Setter(AccessLevel.NONE)
    @Column(nullable = false, length = 20, updatable = false)
    private String number;

    @Setter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false, updatable = false)
    private Equipment equipment;

    @Setter(AccessLevel.NONE)
    @Column(name = "work_request_id", updatable = false)
    private UUID workRequestId;

    @Setter(AccessLevel.NONE)
    @Column(name = "preventive_plan_id", updatable = false)
    private UUID preventivePlanId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private WorkOrderType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority = Priority.MEDIUM;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private WorkOrderStatus status = WorkOrderStatus.NEW;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "planned_start")
    private Instant plannedStart;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "estimated_minutes")
    private Integer estimatedMinutes;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "required_skills", nullable = false, columnDefinition = "text[]")
    private List<String> requiredSkills = new ArrayList<>();

    @Column(name = "downtime_start")
    private Instant downtimeStart;

    @Column(name = "downtime_end")
    private Instant downtimeEnd;

    @Column(name = "actual_start")
    private Instant actualStart;

    @Column(name = "actual_end")
    private Instant actualEnd;

    @Column(name = "symptom_code_id")
    private UUID symptomCodeId;

    @Column(name = "cause_code_id")
    private UUID causeCodeId;

    @Column(name = "remedy_code_id")
    private UUID remedyCodeId;

    @Column(name = "action_report", columnDefinition = "text")
    private String actionReport;

    @Column(name = "external_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal externalCost = BigDecimal.ZERO;

    @Column(name = "loto_required", nullable = false)
    private boolean lotoRequired;

    @Setter(AccessLevel.NONE)
    @Column(name = "loto_completed_at")
    private Instant lotoCompletedAt;

    @Setter(AccessLevel.NONE)
    @Column(name = "loto_completed_by")
    private UUID lotoCompletedBy;

    @Setter(AccessLevel.NONE)
    /** Nul pour un OT préventif généré automatiquement (acteur « système », ADR 0010). */
    @Column(name = "created_by", updatable = false)
    private UUID createdBy;

    @Setter(AccessLevel.NONE)
    @Column(name = "closed_by")
    private UUID closedBy;

    @Setter(AccessLevel.NONE)
    @Column(name = "closed_at")
    private Instant closedAt;

    /** OT préventif par compteur : valeur du compteur au passage DONE (référence de l'échéance, ADR 0010). */
    @Column(name = "meter_value_at_completion", precision = 14, scale = 3)
    private BigDecimal meterValueAtCompletion;

    /** Relevé correspondant, protégé de la purge des relevés IoT (ADR 0012). */
    @Column(name = "completion_reading_id")
    private UUID completionReadingId;

    public WorkOrder(String number, Equipment equipment, WorkOrderType type, String title, UUID createdBy,
            UUID workRequestId) {
        this.number = number;
        this.equipment = equipment;
        this.type = type;
        this.title = title;
        this.createdBy = createdBy;
        this.workRequestId = workRequestId;
    }

    /** OT préventif généré par un plan, sans auteur humain (acteur « système », ADR 0010). */
    static WorkOrder preventive(String number, Equipment equipment, String title, UUID planId) {
        WorkOrder wo = new WorkOrder(number, equipment, WorkOrderType.PREVENTIVE, title, null, null);
        wo.preventivePlanId = planId;
        return wo;
    }

    /** Appelé uniquement par le service après {@link WorkOrderStateMachine#check}. */
    void changeStatus(WorkOrderStatus newStatus) {
        this.status = newStatus;
    }

    void close(UUID by, Instant at) {
        this.closedBy = by;
        this.closedAt = at;
    }

    void completeLockout(UUID by, Instant at) {
        this.lotoCompletedBy = by;
        this.lotoCompletedAt = at;
    }

    public boolean isLockoutCompleted() {
        return lotoCompletedAt != null;
    }

    /** Arrêt machine en cours (début renseigné, fin non renseignée). */
    public boolean hasOpenDowntime() {
        return downtimeStart != null && downtimeEnd == null;
    }
}
