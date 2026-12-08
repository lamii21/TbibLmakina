package ma.emsi.tbiblmakina.stock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.SignedUrl;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.stock.PartDtos.CompatibleEquipment;
import ma.emsi.tbiblmakina.stock.PartDtos.EquipmentPartResponse;
import ma.emsi.tbiblmakina.stock.PartDtos.PartRequest;
import ma.emsi.tbiblmakina.stock.PartDtos.PartResponse;
import ma.emsi.tbiblmakina.stock.PartDtos.PartSupplierRequest;
import ma.emsi.tbiblmakina.stock.PartDtos.PartSupplierResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Catalogue de pièces (EF-30). Lecture : STOCK_READ (tous les rôles sauf l'opérateur, §3.1).
 * Écriture : STOCK_WRITE (magasinier).
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Stock — catalogue")
public class PartController {

    private final PartService partService;
    private final ReorderPointService reorderPointService;

    @GetMapping("/api/parts")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Catalogue paginé (EF-30)",
            description = "Filtres : q (référence, désignation), category, warehouse, belowMinimum (disponible < seuil), "
                    + "criticality, abcClass, equipmentId (compatible). Tri : reference, name, category, warehouse, "
                    + "quantityOnHand, averageUnitCost, criticality, abcClass, createdAt.")
    public PageResponse<PartResponse> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) PartCategory category,
            @RequestParam(required = false) String warehouse,
            @RequestParam(required = false) Boolean belowMinimum,
            @RequestParam(required = false) Criticality criticality,
            @RequestParam(required = false) String abcClass,
            @RequestParam(required = false) UUID equipmentId,
            @ParameterObject Pageable pageable) {
        return partService.search(new PartSpecifications.Filter(q, category, warehouse, belowMinimum, criticality,
                abcClass, equipmentId), pageable);
    }

    @GetMapping("/api/parts/warehouses")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Magasins utilisés (filtre du catalogue)")
    public List<String> warehouses() {
        return partService.warehouses();
    }

    @GetMapping("/api/parts/by-reference/{reference}")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Pièce par sa référence (scan d'une étiquette ou saisie au comptoir)")
    public PartResponse byReference(@PathVariable String reference) {
        return partService.getByReference(reference);
    }

    @GetMapping("/api/parts/{id}")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    public PartResponse get(@PathVariable UUID id) {
        return partService.get(id);
    }

    @PostMapping("/api/parts")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    public ResponseEntity<PartResponse> create(@Valid @RequestBody PartRequest request) {
        PartResponse created = partService.create(request);
        return ResponseEntity.created(URI.create("/api/parts/" + created.id())).body(created);
    }

    @PutMapping("/api/parts/{id}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Operation(summary = "Mise à jour complète (version obligatoire) ; quantités et PMP viennent des mouvements")
    public PartResponse update(@PathVariable UUID id, @Valid @RequestBody PartRequest request) {
        return partService.update(id, request);
    }

    @DeleteMapping("/api/parts/{id}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Operation(summary = "Suppression logique (refusée s'il reste du stock, une réservation ou une demande d'achat ouverte)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        partService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/parts/{id}/reorder-point")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Point de commande dynamique (EI-14) : formule, valeurs et quantité suggérée")
    public ReorderPointService.ReorderPointResponse reorderPoint(@PathVariable UUID id) {
        return reorderPointService.of(id);
    }

    @GetMapping("/api/parts/{id}/suppliers")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    public List<PartSupplierResponse> suppliers(@PathVariable UUID id) {
        return partService.suppliers(id);
    }

    @PutMapping("/api/parts/{id}/suppliers/{supplierId}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Operation(summary = "Ajoute ou met à jour un fournisseur de la pièce (référence, prix, délai en jours)")
    public List<PartSupplierResponse> putSupplier(@PathVariable UUID id, @PathVariable UUID supplierId,
            @Valid @RequestBody PartSupplierRequest request) {
        return partService.putSupplier(id, supplierId, request);
    }

    @DeleteMapping("/api/parts/{id}/suppliers/{supplierId}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    public ResponseEntity<Void> removeSupplier(@PathVariable UUID id, @PathVariable UUID supplierId) {
        partService.removeSupplier(id, supplierId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/parts/{id}/reservations")
    @PreAuthorize("hasAuthority('STOCK_READ') and hasAuthority('WORK_ORDER_READ_ALL')")
    @Operation(summary = "OT ouverts qui réservent la pièce (source d'un transfert d'urgence)")
    public List<PartDtos.PartReservation> reservations(@PathVariable UUID id) {
        return partService.reservations(id);
    }

    @GetMapping("/api/parts/{id}/equipment")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    public List<CompatibleEquipment> equipment(@PathVariable UUID id) {
        return partService.equipment(id);
    }

    @PutMapping("/api/parts/{id}/equipment/{equipmentId}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    public List<CompatibleEquipment> addEquipment(@PathVariable UUID id, @PathVariable UUID equipmentId) {
        return partService.addEquipment(id, equipmentId);
    }

    @DeleteMapping("/api/parts/{id}/equipment/{equipmentId}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    public ResponseEntity<Void> removeEquipment(@PathVariable UUID id, @PathVariable UUID equipmentId) {
        partService.removeEquipment(id, equipmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/api/parts/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Operation(summary = "Photo de la pièce (PNG, JPEG, WebP, 20 Mo max)")
    public PartResponse uploadPhoto(@PathVariable UUID id, @RequestPart("file") MultipartFile file) {
        return partService.uploadPhoto(id, file);
    }

    @GetMapping("/api/parts/{id}/photo")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "URL signée de la photo (10 min)")
    public SignedUrl photo(@PathVariable UUID id) {
        return partService.photoUrl(id);
    }

    @GetMapping("/api/equipment/{equipmentId}/parts")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Pièces compatibles avec un équipement")
    public List<EquipmentPartResponse> partsOfEquipment(@PathVariable UUID equipmentId) {
        return partService.partsOfEquipment(equipmentId);
    }
}
