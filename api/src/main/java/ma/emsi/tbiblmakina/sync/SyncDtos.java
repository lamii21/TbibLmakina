package ma.emsi.tbiblmakina.sync;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentResponse;
import ma.emsi.tbiblmakina.failurecode.FailureCodeDtos.FailureCodeResponse;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;

/** DTO de la synchronisation hors ligne (ADR 0015). */
public final class SyncDtos {

    private SyncDtos() {
    }

    /**
     * Ce qui a changé dans le périmètre du technicien depuis {@code cursor} (ENF-04, ENF-06).
     *
     * @param cursor            curseur à renvoyer au prochain appel
     * @param full              vrai sans curseur : tout le périmètre (premier téléchargement, ou après un 410)
     * @param workOrders        OT affectés dont l'OT ou un élément (gamme, temps, photos, pièces, conflit) a changé ;
     *                          le mobile relit leur détail
     * @param removedWorkOrders OT retirés du téléphone (affectation retirée, OT supprimé)
     * @param equipment         équipements du site créés ou modifiés (avec leur jeton de QR)
     * @param removedEquipment  équipements supprimés
     * @param equipmentDetails  équipements dont les compteurs, documents, pièces compatibles, disponibles ou historique
     *                          ont changé (le mobile relit leur dossier s'il le garde)
     * @param failureCodes      codes de panne créés ou modifiés
     * @param removedFailureCodes codes de panne supprimés
     * @param conflicts         conflits du technicien créés ou résolus
     */
    public record SyncChanges(
            String cursor,
            boolean full,
            List<WorkOrderChange> workOrders,
            List<UUID> removedWorkOrders,
            List<EquipmentResponse> equipment,
            List<UUID> removedEquipment,
            List<UUID> equipmentDetails,
            List<FailureCodeResponse> failureCodes,
            List<UUID> removedFailureCodes,
            List<ConflictSummary> conflicts) {
    }

    public record WorkOrderChange(UUID id, WorkOrderStatus status, long version) {
    }

    /** Conflit vu par le technicien : ce qui attend la décision du responsable, ou la décision prise. */
    public record ConflictSummary(UUID id, UUID workOrderId, UUID taskId, ConflictKind kind, String field,
            SyncConflict.Status status, ConflictResolution resolution) {

        static ConflictSummary from(SyncConflict c) {
            return new ConflictSummary(c.getId(), c.getWorkOrderId(), c.getTaskId(), c.getKind(), c.getField(),
                    c.getStatus(), c.getResolution());
        }
    }

    /** Conflit vu par le responsable (page « Conflits de synchronisation »). */
    public record ConflictResponse(
            UUID id,
            UUID workOrderId,
            String workOrderNumber,
            String equipmentCode,
            UUID taskId,
            PersonRef technician,
            ConflictKind kind,
            String field,
            String baseValue,
            String mobileValue,
            String serverValue,
            java.util.Map<String, Object> payload,
            SyncConflict.Status status,
            ConflictResolution resolution,
            PersonRef resolvedBy,
            Instant resolvedAt,
            String resolutionComment,
            Instant createdAt,
            long version) {
    }

    public record ResolveRequest(@NotNull ConflictResolution resolution, @Size(max = 2000) String comment,
            @NotNull Long version) {
    }
}
