package ma.emsi.tbiblmakina.stock;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.stock.MovementDtos.MovementResponse;

/** DTO de l'onglet « Pièces » d'un OT (EF-33). */
public final class WorkOrderPartDtos {

    private WorkOrderPartDtos() {
    }

    /** Quantité réservée voulue (0 = annuler la réservation). */
    public record ReservationRequest(
            @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal quantity) {
    }

    /** Transfert d'urgence d'une réservation depuis un autre OT (magasinier). */
    public record TransferRequest(
            @NotNull UUID fromWorkOrderId,
            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            @NotBlank @Size(max = 1000) String reason) {
    }

    public record Line(
            UUID partId,
            String reference,
            String name,
            String unit,
            BigDecimal quantityReserved,
            /** Sorties nettes (sorties − retours). */
            BigDecimal quantityIssued,
            /** Disponible de la pièce, tous OT confondus. */
            BigDecimal quantityAvailable,
            /** Coût des sorties nettes (null sans droit sur les coûts). */
            BigDecimal cost) {
    }

    /** Actions permises à l'utilisateur courant, pour l'affichage des boutons (calculées par l'API). */
    public record Capabilities(boolean reserve, boolean issue, boolean giveBack, boolean transfer) {
    }

    public record WorkOrderPartsResponse(
            UUID workOrderId,
            String status,
            List<Line> lines,
            List<MovementResponse> movements,
            /** Coût total des pièces de l'OT en MAD (null sans KPI_READ_ALL / KPI_READ_STOCK). */
            BigDecimal partsCost,
            Capabilities can) {
    }
}
