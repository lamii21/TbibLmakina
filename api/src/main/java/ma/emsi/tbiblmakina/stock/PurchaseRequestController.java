package ma.emsi.tbiblmakina.stock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.stock.PurchaseRequestService.CreateRequest;
import ma.emsi.tbiblmakina.stock.PurchaseRequestService.PurchaseRequestResponse;
import ma.emsi.tbiblmakina.stock.PurchaseRequestService.ReceiveRequest;
import ma.emsi.tbiblmakina.stock.PurchaseRequestService.UpdateRequest;
import ma.emsi.tbiblmakina.stock.PurchaseRequestService.VersionRequest;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Demandes d'achat (EF-32). Lecture : STOCK_READ ; brouillon : STOCK_WRITE ; envoi, réception et
 * annulation : STOCK_VALIDATE (magasinier).
 */
@RestController
@RequestMapping("/api/purchase-requests")
@RequiredArgsConstructor
@Tag(name = "Stock — demandes d'achat")
public class PurchaseRequestController {

    private final PurchaseRequestService service;

    @GetMapping
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Liste paginée (filtres status, partId ; tri : number, createdAt, status, sentAt, receivedAt)")
    public PageResponse<PurchaseRequestResponse> search(@RequestParam(required = false) PurchaseRequestStatus status,
            @RequestParam(required = false) UUID partId, @ParameterObject Pageable pageable) {
        return service.search(status, partId, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    public PurchaseRequestResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Operation(summary = "Demande brouillon (409 PURCHASE_REQUEST_ALREADY_OPEN si la pièce en a déjà une ouverte)")
    public ResponseEntity<PurchaseRequestResponse> create(@Valid @RequestBody CreateRequest request) {
        PurchaseRequestResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/purchase-requests/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Operation(summary = "Modification d'un brouillon (version obligatoire)")
    public PurchaseRequestResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/send")
    @PreAuthorize("hasAuthority('STOCK_VALIDATE')")
    @Operation(summary = "DRAFT → SENT (fournisseur obligatoire)")
    public PurchaseRequestResponse send(@PathVariable UUID id, @Valid @RequestBody VersionRequest request) {
        return service.send(id, request);
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasAuthority('STOCK_VALIDATE')")
    @Operation(summary = "SENT → RECEIVED : crée le mouvement d'entrée (quantité et prix réels, PMP recalculé)")
    public PurchaseRequestResponse receive(@PathVariable UUID id, @Valid @RequestBody ReceiveRequest request) {
        return service.receive(id, request);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('STOCK_VALIDATE')")
    @Operation(summary = "DRAFT ou SENT → CANCELLED")
    public PurchaseRequestResponse cancel(@PathVariable UUID id, @Valid @RequestBody VersionRequest request) {
        return service.cancel(id, request);
    }
}
