package ma.emsi.tbiblmakina.equipment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentRequest;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentResponse;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentTreeNode;
import ma.emsi.tbiblmakina.equipment.dto.LabelSheetRequest;
import ma.emsi.tbiblmakina.equipment.qr.EquipmentLabelService;
import ma.emsi.tbiblmakina.equipment.qr.QrCodeService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Équipements (module 1). Lecture : EQUIPMENT_READ (tous les rôles, matrice §3.1).
 * Écriture et impression d'étiquettes : EQUIPMENT_WRITE (responsable maintenance, admin).
 */
@RestController
@RequestMapping("/api/equipment")
@RequiredArgsConstructor
@Tag(name = "Équipements")
public class EquipmentController {

    private final EquipmentService equipmentService;
    private final EquipmentLabelService labelService;
    private final QrCodeService qrCodeService;

    @GetMapping
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    @Operation(summary = "Recherche paginée (EF-01)",
            description = "Filtres combinables ; areaId d'un atelier inclut ses lignes. "
                    + "Tri : code, name, criticality, status, family, createdAt.")
    public PageResponse<EquipmentResponse> search(
            @RequestParam(required = false) UUID siteId,
            @RequestParam(required = false) UUID areaId,
            @RequestParam(required = false) Criticality criticality,
            @RequestParam(required = false) EquipmentStatus status,
            @RequestParam(required = false) EquipmentFamily family,
            @RequestParam(required = false) UUID parentId,
            @RequestParam(required = false) String q,
            @ParameterObject Pageable pageable) {
        return equipmentService.search(siteId, areaId, criticality, status, family, parentId, q, pageable);
    }

    @GetMapping("/tree")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    @Operation(summary = "Arborescence site > atelier > ligne > machine > sous-ensembles (EF-01)")
    public List<EquipmentTreeNode> tree(@RequestParam(required = false) UUID siteId) {
        return equipmentService.tree(siteId);
    }

    @GetMapping("/by-qr/{token}")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    @Operation(summary = "Équipement correspondant au jeton d'un QR code scanné")
    public EquipmentResponse byQr(@PathVariable String token) {
        return equipmentService.getByQrToken(token);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    public EquipmentResponse get(@PathVariable UUID id) {
        return equipmentService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    public ResponseEntity<EquipmentResponse> create(@Valid @RequestBody EquipmentRequest request) {
        EquipmentResponse created = equipmentService.create(request);
        return ResponseEntity.created(URI.create("/api/equipment/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    @Operation(summary = "Mise à jour complète (version obligatoire). Changer de zone déplace aussi les sous-ensembles.")
    public EquipmentResponse update(@PathVariable UUID id, @Valid @RequestBody EquipmentRequest request) {
        return equipmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    @Operation(summary = "Suppression logique (refusée s'il reste des sous-ensembles, DI, OT ou plans préventifs)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        equipmentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/{id}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    @Operation(summary = "Image du QR code (EF-04)")
    public ResponseEntity<byte[]> qrCode(@PathVariable UUID id, @RequestParam(defaultValue = "320") int size) {
        EquipmentResponse equipment = equipmentService.get(id);
        byte[] png = qrCodeService.png(equipment.qrUrl(), Math.clamp(size, 64, 1024));
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate()).body(png);
    }

    @PostMapping(value = "/labels", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    @Operation(summary = "Planche A4 d'étiquettes QR, gabarit Avery L7160 (21 par page, EF-04)")
    public ResponseEntity<byte[]> labels(@Valid @RequestBody LabelSheetRequest request) {
        byte[] pdf = labelService.sheet(request.ids(), request.startPosition());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename("etiquettes-qr.pdf").build().toString())
                .body(pdf);
    }
}
