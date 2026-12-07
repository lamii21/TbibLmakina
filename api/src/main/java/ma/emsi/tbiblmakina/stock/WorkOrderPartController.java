package ma.emsi.tbiblmakina.stock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.ReservationRequest;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.TransferRequest;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.WorkOrderPartsResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Onglet « Pièces » d'un OT (EF-33) : réservations, transfert d'urgence, sorties, retours, coût. */
@RestController
@RequestMapping("/api/work-orders/{workOrderId}/parts")
@RequiredArgsConstructor
@Tag(name = "Stock — pièces d'un OT")
public class WorkOrderPartController {

    private final WorkOrderPartService service;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('WORK_ORDER_READ_ALL', 'WORK_ORDER_READ_ASSIGNED')")
    @Operation(summary = "Pièces réservées et sorties, mouvements, coût et actions permises")
    public WorkOrderPartsResponse list(@PathVariable UUID workOrderId) {
        return service.list(workOrderId);
    }

    @PutMapping("/{partId}/reservation")
    @PreAuthorize("hasAnyAuthority('WORK_ORDER_UPDATE_ALL', 'WORK_ORDER_UPDATE_ASSIGNED', 'STOCK_WRITE')")
    @Operation(summary = "Réservation d'une pièce (quantité voulue, 0 pour annuler)",
            description = "Une hausse est limitée au disponible (409 INSUFFICIENT_STOCK). Technicien : ses OT seulement.")
    public WorkOrderPartsResponse reserve(@PathVariable UUID workOrderId, @PathVariable UUID partId,
            @Valid @RequestBody ReservationRequest request) {
        return service.reserve(workOrderId, partId, request);
    }

    @PostMapping("/{partId}/reservation/transfer")
    @PreAuthorize("hasAuthority('STOCK_VALIDATE')")
    @Operation(summary = "Transfert d'urgence d'une réservation depuis un autre OT (magasinier, motif obligatoire)",
            description = "Les responsables du site de l'OT source sont notifiés ; l'opération est tracée dans l'audit.")
    public WorkOrderPartsResponse transfer(@PathVariable UUID workOrderId, @PathVariable UUID partId,
            @Valid @RequestBody TransferRequest request) {
        return service.transfer(workOrderId, partId, request);
    }
}
