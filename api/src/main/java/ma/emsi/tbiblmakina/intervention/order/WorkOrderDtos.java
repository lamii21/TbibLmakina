package ma.emsi.tbiblmakina.intervention.order;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.AttachmentResponse;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.equipment.EquipmentStatus;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;

/** DTO des ordres de travail (EF-12 à EF-17). */
public final class WorkOrderDtos {

    private WorkOrderDtos() {
    }

    // ---- Requêtes ----

    /** Création directe d'un OT (sans DI). Avec techniciens et date prévue, l'OT passe directement PLANNED. */
    public record WorkOrderCreateRequest(
            UUID id,
            @NotNull UUID equipmentId,
            @NotNull WorkOrderType type,
            Priority priority,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 5000) String description,
            Instant plannedStart,
            Instant dueAt,
            @Positive Integer estimatedMinutes,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> requiredSkills,
            @Size(max = 10) Set<UUID> technicianIds,
            UUID leadTechnicianId,
            /** Machine à l'arrêt depuis cet instant (EF-16) ; null = pas d'arrêt. */
            Instant downtimeStart) {
    }

    /** Mise à jour complète des informations de planification (pas du statut ni du rapport). */
    public record WorkOrderUpdateRequest(
            @NotNull WorkOrderType type,
            @NotNull Priority priority,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 5000) String description,
            Instant plannedStart,
            Instant dueAt,
            @Positive Integer estimatedMinutes,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> requiredSkills,
            @DecimalMin("0") BigDecimal externalCost,
            @NotNull Long version) {
    }

    /**
     * Changement de statut (EF-14, ADR 0009).
     *
     * @param machineRestartedAt passage DONE : heure de remise en marche (obligatoire si un arrêt est ouvert)
     * @param machineStoppedAgain réouverture DONE → IN_PROGRESS : la machine est de nouveau à l'arrêt
     */
    /**
     * Changement de statut. Champs de synchronisation du mobile hors ligne (ADR 0015), facultatifs :
     * {@code baseVersion} = version de l'OT lue par le téléphone au moment de la saisie (active la résolution des
     * conflits du §7.1 au lieu du verrouillage optimiste), {@code occurredAt} = heure réelle de la transition
     * (début / fin d'intervention), {@code operationId} = id de l'opération de la file (rejeu sans doublon).
     */
    public record TransitionRequest(
            @NotNull WorkOrderStatus to,
            @Size(max = 2000) String comment,
            @NotNull Long version,
            Instant machineRestartedAt,
            Boolean machineStoppedAgain,
            Long baseVersion,
            Instant occurredAt,
            UUID operationId) {

        public TransitionRequest(WorkOrderStatus to, String comment, Long version, Instant machineRestartedAt,
                Boolean machineStoppedAgain) {
            this(to, comment, version, machineRestartedAt, machineStoppedAgain, null, null, null);
        }
    }

    public record AssignmentRequest(
            @NotNull @Size(max = 10) Set<UUID> technicianIds,
            UUID leadTechnicianId,
            @NotNull Long version) {
    }

    /** Glisser-déposer du planning : nouvelle date, et éventuellement nouveaux techniciens. */
    public record ScheduleRequest(
            @NotNull Instant plannedStart,
            @Size(max = 10) Set<UUID> technicianIds,
            @NotNull Long version) {
    }

    /**
     * Rapport. Avec {@code base} (valeurs lues par le mobile au moment de la saisie hors ligne, ADR 0015), la
     * fusion se fait champ par champ au lieu du verrouillage optimiste : un champ modifié des deux côtés devient
     * un conflit tranché par le responsable.
     */
    public record ReportRequest(
            UUID symptomCodeId,
            UUID causeCodeId,
            UUID remedyCodeId,
            @Size(max = 10000) String actionReport,
            @NotNull Long version,
            ReportBase base,
            UUID operationId) {

        public ReportRequest(UUID symptomCodeId, UUID causeCodeId, UUID remedyCodeId, String actionReport,
                Long version) {
            this(symptomCodeId, causeCodeId, remedyCodeId, actionReport, version, null, null);
        }
    }

    /** Valeurs du rapport lues par le mobile avant sa saisie hors ligne. */
    public record ReportBase(UUID symptomCodeId, UUID causeCodeId, UUID remedyCodeId, String actionReport) {
    }

    /** Correction des horodatages d'arrêt jusqu'à la clôture (EF-16). */
    public record DowntimeRequest(Instant downtimeStart, Instant downtimeEnd, @NotNull Long version) {
    }

    /** Saisie a posteriori d'un temps (id facultatif : idempotent). */
    public record LaborEntryRequest(
            UUID id,
            UUID technicianId,
            @NotNull Instant startedAt,
            @NotNull Instant finishedAt,
            @Size(max = 1000) String notes,
            /** Heure de la saisie sur le téléphone (technicien retiré depuis, ADR 0015) ; à défaut finishedAt. */
            Instant occurredAt) {

        public LaborEntryRequest(UUID id, UUID technicianId, Instant startedAt, Instant finishedAt, String notes) {
            this(id, technicianId, startedAt, finishedAt, notes, null);
        }
    }

    public record LaborStartRequest(@Size(max = 1000) String notes) {
    }

    public record LockoutStepRequest(boolean checked) {
    }

    // ---- Réponses ----

    public record EquipmentRef(UUID id, String code, String name, Criticality criticality, EquipmentStatus status,
            String areaName) {
    }

    public record AssigneeRef(UUID id, String name, boolean lead) {
    }

    public record FailureCodeRef(UUID id, FailureCodeType type, String code, String labelFr, String labelAr) {
    }

    public record WorkOrderSummary(
            UUID id,
            String number,
            String title,
            WorkOrderType type,
            Priority priority,
            WorkOrderStatus status,
            EquipmentRef equipment,
            Instant plannedStart,
            Instant dueAt,
            Integer estimatedMinutes,
            List<AssigneeRef> assignees,
            boolean lotoRequired,
            boolean lotoCompleted,
            UUID workRequestId,
            Instant downtimeStart,
            Instant downtimeEnd,
            Instant createdAt,
            Instant updatedAt,
            Long version,
            /** Statuts que l'utilisateur courant peut atteindre (colonnes autorisées du Kanban). */
            Set<WorkOrderStatus> allowedTransitions) {
    }

    public record StatusChangeResponse(UUID id, WorkOrderStatus fromStatus, WorkOrderStatus toStatus,
            PersonRef changedBy, Instant changedAt, String comment) {
    }

    public record LaborResponse(UUID id, PersonRef technician, Instant startedAt, Instant finishedAt, long minutes,
            String notes) {
    }

    public record LockoutStepResponse(UUID id, int position, String labelFr, String labelAr, PersonRef checkedBy,
            Instant checkedAt) {
    }

    public record LockoutResponse(boolean required, boolean completed, Instant completedAt, PersonRef completedBy,
            boolean proofPhoto, List<LockoutStepResponse> steps) {
    }

    public record WorkOrderDetail(
            WorkOrderSummary summary,
            String description,
            List<String> requiredSkills,
            Instant actualStart,
            Instant actualEnd,
            /** Durée d'arrêt en minutes (null si pas d'arrêt ou arrêt en cours). */
            Long downtimeMinutes,
            FailureCodeRef symptomCode,
            FailureCodeRef causeCode,
            FailureCodeRef remedyCode,
            String actionReport,
            /** Visible seulement avec KPI_READ_ALL (coûts). */
            BigDecimal externalCost,
            PersonRef createdBy,
            PersonRef closedBy,
            Instant closedAt,
            String workRequestNumber,
            LockoutResponse lockout,
            List<LaborResponse> labor,
            long totalLaborMinutes,
            List<AttachmentResponse> attachments,
            List<StatusChangeResponse> statusHistory,
            /** OT préventif : plan d'origine (nul sinon). */
            PreventivePlanRef preventivePlan,
            /** Avancement de la gamme opératoire (total 0 si l'OT n'en a pas). */
            TaskProgress tasks,
            /** OT préventif par compteur : valeur du compteur au passage DONE. */
            BigDecimal meterValueAtCompletion,
            /**
             * Coût des pièces consommées en MAD (sorties − retours, au coût de chaque mouvement,
             * EF-33) ; visible seulement avec KPI_READ_ALL ou KPI_READ_STOCK.
             */
            BigDecimal partsCost) {
    }

    public record PreventivePlanRef(UUID id, String name) {
    }

    public record TaskProgress(long total, long done, long outOfRange) {
    }

    public record TechnicianResponse(UUID id, String name, String siteCode) {
    }

    public record WorkloadDay(LocalDate date, int workOrders, long plannedMinutes) {
    }

    public record TechnicianWorkload(UUID id, String name, String siteCode, List<WorkloadDay> days) {
    }

    public record WorkloadResponse(LocalDate from, LocalDate to, String zone, List<TechnicianWorkload> technicians) {
    }
}
