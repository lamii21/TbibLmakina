package ma.emsi.tbiblmakina.preventive;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.intervention.Priority;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

/**
 * Plan préventif d'un équipement (EF-20, EF-21) : règle qui génère des OT par calendrier, par
 * compteur ou en mode mixte. {@code nextDueDate} / {@code nextDueMeterValue} sont un cache du
 * calcul de {@link PreventiveSchedule} (ADR 0010).
 */
@Entity
@Table(name = "preventive_plans")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PreventivePlan extends BaseEntity {

    @Setter(AccessLevel.NONE)
    @Column(name = "equipment_id", nullable = false, updatable = false)
    private UUID equipmentId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, length = 10)
    private TriggerType triggerType;

    @Column(name = "interval_value")
    private Integer intervalValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "interval_unit", length = 5)
    private IntervalUnit intervalUnit;

    @Column(name = "meter_id")
    private UUID meterId;

    @Column(name = "meter_interval", precision = 14, scale = 3)
    private BigDecimal meterInterval;

    @Column(name = "lead_time_days", nullable = false)
    private int leadTimeDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_priority", nullable = false, length = 10)
    private Priority defaultPriority = Priority.MEDIUM;

    @Column(name = "estimated_minutes")
    private Integer estimatedMinutes;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "required_skills", nullable = false, columnDefinition = "text[]")
    private List<String> requiredSkills = new ArrayList<>();

    @Column(name = "default_technician_id")
    private UUID defaultTechnicianId;

    /** Référence de départ du calendrier : dernier entretien connu ou date de création du plan. */
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /** Référence de départ du compteur : valeur au dernier entretien connu. */
    @Column(name = "meter_start_value", precision = 14, scale = 3)
    private BigDecimal meterStartValue;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @Column(name = "next_due_meter_value", precision = 14, scale = 3)
    private BigDecimal nextDueMeterValue;

    @Column(name = "last_generated_at")
    private Instant lastGeneratedAt;

    @Column(nullable = false)
    private boolean active = true;

    public PreventivePlan(UUID equipmentId, String name, TriggerType triggerType, LocalDate startDate) {
        this.equipmentId = equipmentId;
        this.name = name;
        this.triggerType = triggerType;
        this.startDate = startDate;
    }

    public PreventiveSchedule.Rule rule() {
        return new PreventiveSchedule.Rule(triggerType, intervalValue, intervalUnit, meterInterval, leadTimeDays,
                startDate, meterStartValue);
    }

    /** Met à jour le cache de l'échéance. */
    public void cacheSchedule(PreventiveSchedule.Result result) {
        this.nextDueDate = result.nextDueDate();
        this.nextDueMeterValue = result.nextDueMeterValue();
    }
}
