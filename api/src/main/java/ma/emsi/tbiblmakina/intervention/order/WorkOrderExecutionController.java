package ma.emsi.tbiblmakina.intervention.order;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.AttachmentKind;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.AttachmentResponse;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.SignedUrl;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.Upload;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.DowntimeRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LaborEntryRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LaborStartRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LockoutResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LockoutStepRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.ReportRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderDetail;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Exécution d'un OT : rapport, temps, photos, signature, consignation (EF-15, EF-16, EI-07). */
@RestController
@RequestMapping("/api/work-orders/{id}")
@RequiredArgsConstructor
@Tag(name = "Interventions — exécution")
public class WorkOrderExecutionController {

    private static final String EXECUTE = "hasAnyAuthority('WORK_ORDER_UPDATE_ALL', 'WORK_ORDER_UPDATE_ASSIGNED')";

    private final WorkOrderExecutionService service;

    @PutMapping("/report")
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Rapport : codes symptôme / cause / remède et action réalisée")
    public WorkOrderDetail report(@PathVariable UUID id, @Valid @RequestBody ReportRequest request) {
        return service.report(id, request);
    }

    @PostMapping("/labor/start")
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Démarre le chronomètre du technicien connecté")
    public WorkOrderDetail startLabor(@PathVariable UUID id,
            @Valid @RequestBody(required = false) LaborStartRequest request) {
        return service.startLabor(id, request == null ? null : request.notes());
    }

    @PostMapping("/labor/stop")
    @PreAuthorize(EXECUTE)
    public WorkOrderDetail stopLabor(@PathVariable UUID id) {
        return service.stopLabor(id);
    }

    @PostMapping("/labor")
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Saisie a posteriori d'un temps (début et fin)")
    public WorkOrderDetail addLabor(@PathVariable UUID id, @Valid @RequestBody LaborEntryRequest request) {
        return service.addLabor(id, request);
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Photo avant/après, signature ou preuve de consignation (PNG, JPEG, WebP ; 20 Mo)",
            description = "id (UUID v7) facultatif, fourni par le mobile : un renvoi du même fichier répond 200 avec "
                    + "la pièce jointe existante ; le même id avec un autre fichier répond 409 DATA_INTEGRITY_VIOLATION.")
    public ResponseEntity<AttachmentResponse> upload(@PathVariable UUID id, @RequestPart("file") MultipartFile file,
            @RequestParam AttachmentKind kind, @RequestParam(name = "id", required = false) UUID clientId,
            @RequestParam(required = false) java.time.Instant occurredAt) {
        Upload upload = service.upload(id, file, kind, clientId, occurredAt);
        if (upload.replayed()) {
            return ResponseEntity.ok(upload.attachment());
        }
        return ResponseEntity.created(URI.create("/api/work-orders/" + id + "/attachments/" + upload.attachment().id()))
                .body(upload.attachment());
    }

    @GetMapping("/attachments")
    @PreAuthorize(WorkOrderController.READ)
    public List<AttachmentResponse> attachments(@PathVariable UUID id) {
        return service.attachments(id);
    }

    @GetMapping("/attachments/{attachmentId}/url")
    @PreAuthorize(WorkOrderController.READ)
    @Operation(summary = "URL de lecture signée, valable 10 minutes")
    public SignedUrl attachmentUrl(@PathVariable UUID id, @PathVariable UUID attachmentId) {
        return service.attachmentUrl(id, attachmentId);
    }

    @GetMapping("/lockout")
    @PreAuthorize(WorkOrderController.READ)
    @Operation(summary = "Consignation LOTO : étapes, preuve photo, état")
    public LockoutResponse lockout(@PathVariable UUID id) {
        return service.lockout(id);
    }

    @PutMapping("/lockout/steps/{stepId}")
    @PreAuthorize(EXECUTE)
    public LockoutResponse checkStep(@PathVariable UUID id, @PathVariable UUID stepId,
            @RequestBody LockoutStepRequest request) {
        return service.checkStep(id, stepId, request.checked());
    }

    @PostMapping("/lockout/complete")
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Valide la consignation (toutes les étapes cochées + photo LOTO_PROOF)")
    public LockoutResponse completeLockout(@PathVariable UUID id) {
        return service.completeLockout(id);
    }

    @PutMapping("/downtime")
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Corrige le début / la fin d'arrêt machine jusqu'à la clôture (ADR 0009)")
    public WorkOrderDetail downtime(@PathVariable UUID id, @Valid @RequestBody DowntimeRequest request) {
        return service.downtime(id, request);
    }
}
