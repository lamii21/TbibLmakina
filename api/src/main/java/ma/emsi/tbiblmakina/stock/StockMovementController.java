package ma.emsi.tbiblmakina.stock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.auth.ClientType;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.stock.MovementDtos.AdjustmentRequest;
import ma.emsi.tbiblmakina.stock.MovementDtos.MovementResponse;
import ma.emsi.tbiblmakina.stock.MovementDtos.MovementResult;
import ma.emsi.tbiblmakina.stock.MovementDtos.ReceiptRequest;
import ma.emsi.tbiblmakina.stock.MovementDtos.WorkOrderMovementRequest;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Mouvements de stock (EF-31). Entrée : STOCK_WRITE ; inventaire : STOCK_VALIDATE (magasinier) ;
 * sortie et retour sur un OT : STOCK_ISSUE (technicien sur ses OT, magasinier, ADR 0004).
 * Un id client déjà connu renvoie le mouvement existant (200) sans le rejouer.
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Stock — mouvements")
public class StockMovementController {

    private final StockMovementService movementService;
    private final StockDiscrepancyNotifier discrepancyNotifier;

    @PostMapping("/api/stock/receipts")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Operation(summary = "Entrée en stock (prix d'achat) : recalcule le PMP")
    public ResponseEntity<MovementResult> receipt(@Valid @RequestBody ReceiptRequest request) {
        return respond(movementService.receipt(request));
    }

    @PostMapping("/api/stock/adjustments")
    @PreAuthorize("hasAuthority('STOCK_VALIDATE')")
    @Operation(summary = "Inventaire : quantité comptée et motif ; l'écart devient un ajustement valorisé au PMP")
    public ResponseEntity<MovementResult> adjustment(@Valid @RequestBody AdjustmentRequest request) {
        return respond(movementService.adjustment(request));
    }

    @PostMapping("/api/work-orders/{workOrderId}/parts/issues")
    @PreAuthorize("hasAuthority('STOCK_ISSUE')")
    @Operation(summary = "Sortie de pièce sur un OT (EF-31, ADR 0004)",
            description = "Limitée au disponible + la réservation de l'OT (409 INSUFFICIENT_STOCK), "
                    + "valorisée au PMP du moment ; consomme d'abord la réservation de l'OT. Depuis le mobile "
                    + "(X-Client: mobile), un refus prévient les magasiniers d'un écart de stock (ADR 0014).")
    public ResponseEntity<MovementResult> issue(@PathVariable UUID workOrderId,
            @Valid @RequestBody WorkOrderMovementRequest request,
            @RequestHeader(name = ClientType.HEADER, required = false) String client) {
        try {
            return respond(movementService.issue(workOrderId, request));
        } catch (ApiException e) {
            // La transaction du mouvement est déjà annulée : la notification a la sienne.
            if (ClientType.fromHeader(client) == ClientType.MOBILE && ErrorCodes.INSUFFICIENT_STOCK.equals(e.getCode())) {
                discrepancyNotifier.refusedIssue(workOrderId, request, e);
            }
            throw e;
        }
    }

    @PostMapping("/api/work-orders/{workOrderId}/parts/returns")
    @PreAuthorize("hasAuthority('STOCK_ISSUE')")
    @Operation(summary = "Retour d'une pièce non utilisée sur l'OT d'origine",
            description = "Limité aux sorties nettes de l'OT (409 RETURN_EXCEEDS_ISSUED), valorisé à leur coût.")
    public ResponseEntity<MovementResult> giveBack(@PathVariable UUID workOrderId,
            @Valid @RequestBody WorkOrderMovementRequest request) {
        return respond(movementService.giveBack(workOrderId, request));
    }

    @GetMapping("/api/parts/{partId}/movements")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Historique des mouvements d'une pièce (tri : occurredAt, type, createdAt)")
    public PageResponse<MovementResponse> ofPart(@PathVariable UUID partId, @ParameterObject Pageable pageable) {
        return movementService.ofPart(partId, pageable);
    }

    private static ResponseEntity<MovementResult> respond(MovementResult result) {
        return ResponseEntity.status(result.replayed() || result.movement() == null ? HttpStatus.OK : HttpStatus.CREATED)
                .body(result);
    }
}
