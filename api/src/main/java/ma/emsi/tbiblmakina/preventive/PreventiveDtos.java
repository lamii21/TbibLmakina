package ma.emsi.tbiblmakina.preventive;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.order.TaskType;
import ma.emsi.tbiblmakina.preventive.PlanQueries.EquipmentRef;
import ma.emsi.tbiblmakina.preventive.PlanQueries.MeterRef;
import ma.emsi.tbiblmakina.preventive.PlanQueries.WorkOrderRef;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.DueReason;

/** DTO des plans préventifs et de leurs gammes (EF-20 à EF-24). */
public final class PreventiveDtos {

    private PreventiveDtos() {
    }

    // ---- Requêtes ----

    /** Étape de gamme ; l'ordre de la liste donne l'ordre des étapes. {@code id} garde une étape existante. */
    public record PlanTaskRequest(
            UUID id,
            @NotNull TaskType type,
            @NotBlank @Size(max = 300) String label,
            @Size(max = 16) String unit,
            BigDecimal minValue,
            BigDecimal maxValue) {
    }

    /**
     * Création (id facultatif) ou mise à jour complète (version obligatoire) d'un plan et de sa gamme.
     *
     * @param startDate référence de départ du calendrier (aujourd'hui par défaut)
     * @param meterStartValue référence de départ du compteur (valeur courante par défaut)
     */
    public record PlanRequest(
            UUID id,
            @NotNull UUID equipmentId,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 5000) String description,
            @NotNull TriggerType triggerType,
            @Positive @Max(3650) Integer intervalValue,
            IntervalUnit intervalUnit,
            UUID meterId,
            @Positive BigDecimal meterInterval,
            @PositiveOrZero @Max(365) Integer leadTimeDays,
            Priority priority,
            @Positive @Max(100_000) Integer estimatedMinutes,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> requiredSkills,
            UUID defaultTechnicianId,
            LocalDate startDate,
            @DecimalMin("0") BigDecimal meterStartValue,
            Boolean active,
            @Size(max = 50) List<@Valid @NotNull PlanTaskRequest> tasks,
            Long version) {
    }

    // ---- Réponses ----

    public record PlanTaskResponse(UUID id, int position, TaskType type, String label, String unit,
            BigDecimal minValue, BigDecimal maxValue) {

        static PlanTaskResponse from(PlanTask t) {
            return new PlanTaskResponse(t.getId(), t.getPosition(), t.getTaskType(), t.getLabel(), t.getUnit(),
                    t.getMinValue(), t.getMaxValue());
        }
    }

    /**
     * Échéance calculée (ADR 0010).
     *
     * @param overdueDays « en retard de X jours » (calendrier)
     * @param overdueMeterUnits « en retard de X h / cycles » (compteur), dans l'unité du compteur
     * @param dueNow le plan génère un OT au prochain passage de la tâche (délai d'anticipation compris)
     */
    public record ScheduleView(
            LocalDate lastDoneDate,
            BigDecimal lastDoneMeterValue,
            LocalDate nextDueDate,
            BigDecimal nextDueMeterValue,
            LocalDate projectedMeterDueDate,
            LocalDate effectiveDueDate,
            BigDecimal meterRatePerDay,
            long overdueDays,
            BigDecimal overdueMeterUnits,
            boolean overdue,
            boolean dueNow,
            DueReason reason) {
    }

    public record PlanSummary(
            UUID id,
            EquipmentRef equipment,
            String name,
            TriggerType triggerType,
            Integer intervalValue,
            IntervalUnit intervalUnit,
            MeterRef meter,
            BigDecimal meterInterval,
            int leadTimeDays,
            Priority priority,
            Integer estimatedMinutes,
            PersonRef defaultTechnician,
            boolean active,
            int taskCount,
            ScheduleView schedule,
            WorkOrderRef openWorkOrder,
            Instant lastGeneratedAt,
            Long version) {
    }

    public record PlanDetail(
            PlanSummary summary,
            String description,
            List<String> requiredSkills,
            LocalDate startDate,
            BigDecimal meterStartValue,
            List<PlanTaskResponse> tasks,
            Instant createdAt,
            Instant updatedAt) {
    }

    /** Résultat de « générer maintenant » : l'OT créé, ou l'OT déjà ouvert. */
    public record GenerationResponse(boolean created, WorkOrderRef workOrder) {
    }
}
