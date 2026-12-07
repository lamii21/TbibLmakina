package ma.emsi.tbiblmakina.stock;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.stock.PartDtos.PartResponse;

/** DTO des mouvements de stock (EF-31). L'id (UUID v7) facultatif rend chaque saisie idempotente. */
public final class MovementDtos {

    private MovementDtos() {
    }

    /** Entrée en stock hors demande d'achat (réception directe, retour fournisseur réintégré...). */
    public record ReceiptRequest(
            UUID id,
            @NotNull UUID partId,
            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 4) BigDecimal unitCost,
            Instant occurredAt,
            @Size(max = 1000) String reason) {
    }

    /** Inventaire : quantité comptée ; l'écart avec le stock physique devient un ajustement. */
    public record AdjustmentRequest(
            UUID id,
            @NotNull UUID partId,
            @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal countedQuantity,
            @NotBlank @Size(max = 1000) String reason,
            Instant occurredAt) {
    }

    /** Sortie ou retour d'une pièce sur un OT. */
    public record WorkOrderMovementRequest(
            UUID id,
            @NotNull UUID partId,
            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            Instant occurredAt,
            @Size(max = 1000) String reason) {
    }

    public record WorkOrderRef(UUID id, String number) {
    }

    public record PurchaseRequestRef(UUID id, String number) {
    }

    public record MovementResponse(
            UUID id,
            UUID partId,
            String partReference,
            String partName,
            MovementType type,
            BigDecimal quantity,
            /** Effet sur le stock physique (négatif pour une sortie). */
            BigDecimal signedQuantity,
            BigDecimal unitCost,
            /** Valeur signée du mouvement en MAD. */
            BigDecimal value,
            WorkOrderRef workOrder,
            PurchaseRequestRef purchaseRequest,
            PersonRef performedBy,
            Instant occurredAt,
            String reason,
            Instant createdAt) {
    }

    /** Résultat d'une saisie : le mouvement (nul si l'inventaire ne trouve aucun écart) et la pièce à jour. */
    public record MovementResult(MovementResponse movement, PartResponse part, boolean replayed) {
    }
}
