package ma.emsi.tbiblmakina.equipment.document;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.equipment.document.EquipmentDocumentService.SignedUrl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Documents et photos d'un équipement (EF-03), stockés dans MinIO. */
@RestController
@RequestMapping("/api/equipment/{equipmentId}/documents")
@RequiredArgsConstructor
@Tag(name = "Équipements — documents")
public class EquipmentDocumentController {

    private final EquipmentDocumentService documentService;

    @GetMapping
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    public List<EquipmentDocumentResponse> list(@PathVariable UUID equipmentId) {
        return documentService.list(equipmentId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    @Operation(summary = "Envoi d'un document : PDF, PNG, JPEG ou WebP, 20 Mo maximum")
    public ResponseEntity<EquipmentDocumentResponse> upload(@PathVariable UUID equipmentId,
            @RequestPart("file") MultipartFile file,
            @RequestParam DocumentType docType,
            @RequestParam(required = false) String title) {
        EquipmentDocumentResponse created = documentService.upload(equipmentId, file, docType, title);
        return ResponseEntity.created(URI.create("/api/equipment/" + equipmentId + "/documents/" + created.id()))
                .body(created);
    }

    @GetMapping("/{documentId}/url")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    @Operation(summary = "URL de lecture signée, valable 10 minutes")
    public SignedUrl signedUrl(@PathVariable UUID equipmentId, @PathVariable UUID documentId) {
        return documentService.signedUrl(equipmentId, documentId);
    }

    @DeleteMapping("/{documentId}")
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    public ResponseEntity<Void> delete(@PathVariable UUID equipmentId, @PathVariable UUID documentId) {
        documentService.delete(equipmentId, documentId);
        return ResponseEntity.noContent().build();
    }
}
