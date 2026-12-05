package ma.emsi.tbiblmakina.intervention.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.EquipmentRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.FailureCodeRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderType;

/** DTO des demandes d'intervention (EF-10 à EF-12). */
public final class WorkRequestDtos {

    private WorkRequestDtos() {
    }

    /**
     * Signalement d'une panne. L'équipement est désigné par {@code equipmentId} ou par le
     * {@code qrToken} scanné (exactement l'un des deux).
     */
    public record WorkRequestCreateRequest(
            UUID id,
            UUID equipmentId,
            @Size(max = 64) String qrToken,
            @NotBlank @Size(max = 2000) String description,
            Priority urgency,
            boolean equipmentStopped,
            /** Heure du constat ; maintenant par défaut. */
            Instant observedAt,
            UUID symptomCodeId,
            WorkRequestSource source) {
    }

    public record ReviewRequest(@Size(max = 2000) String comment, @NotNull Long version) {
    }

    public record RejectRequest(@NotBlank @Size(max = 2000) String reason, @NotNull Long version) {
    }

    /** Transformation en OT (EF-12) : type, priorité, date prévue, durée estimée, compétences, techniciens. */
    public record ConvertRequest(
            UUID workOrderId,
            @NotNull WorkOrderType type,
            Priority priority,
            @Size(max = 200) String title,
            Instant plannedStart,
            Instant dueAt,
            @Positive Integer estimatedMinutes,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> requiredSkills,
            @Size(max = 10) Set<UUID> technicianIds,
            UUID leadTechnicianId,
            @NotNull Long version) {
    }

    public record WorkOrderRef(UUID id, String number) {
    }

    public record WorkRequestResponse(
            UUID id,
            String number,
            EquipmentRef equipment,
            PersonRef requestedBy,
            String description,
            Priority urgency,
            boolean equipmentStopped,
            Instant observedAt,
            WorkRequestSource source,
            WorkRequestStatus status,
            FailureCodeRef symptomCode,
            PersonRef reviewedBy,
            Instant reviewedAt,
            String rejectionReason,
            WorkOrderRef workOrder,
            long photoCount,
            Instant createdAt,
            Instant updatedAt,
            Long version) {
    }
}
