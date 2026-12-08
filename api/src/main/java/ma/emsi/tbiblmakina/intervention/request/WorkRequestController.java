package ma.emsi.tbiblmakina.intervention.request;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.AttachmentResponse;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.SignedUrl;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.Upload;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.ConvertRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.RejectRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.ReviewRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestCreateRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Demandes d'intervention (EF-10 à EF-12). Un opérateur ne voit que les siennes. */
@RestController
@RequestMapping("/api/work-requests")
@RequiredArgsConstructor
@Tag(name = "Interventions — demandes (DI)")
public class WorkRequestController {

    private static final String READ = "hasAnyAuthority('WORK_REQUEST_READ_ALL', 'WORK_REQUEST_READ_OWN')";
    private static final String VALIDATE = "hasAuthority('WORK_REQUEST_VALIDATE')";

    private final WorkRequestService service;

    @PostMapping
    @PreAuthorize("hasAuthority('WORK_REQUEST_CREATE')")
    @Operation(summary = "Signalement d'une panne (equipmentId ou qrToken)",
            description = "Numéro DI-AAAA-NNNNNN attribué par le serveur. equipmentStopped=true : l'équipement passe "
                    + "« en panne » et l'arrêt commence à observedAt. Les responsables du site sont notifiés.")
    public ResponseEntity<WorkRequestResponse> create(@Valid @RequestBody WorkRequestCreateRequest request) {
        WorkRequestResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/work-requests/" + created.id())).body(created);
    }

    @GetMapping
    @PreAuthorize(READ)
    @Operation(summary = "Liste paginée (tri : createdAt, observedAt, urgency, number, status)",
            description = "mine=true : uniquement mes DI (toujours le cas pour un opérateur).")
    public PageResponse<WorkRequestResponse> search(
            @RequestParam(required = false) Set<WorkRequestStatus> status,
            @RequestParam(required = false) UUID equipmentId,
            @RequestParam(required = false) Set<Priority> urgency,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean mine,
            @ParameterObject Pageable pageable) {
        return service.search(status, equipmentId, urgency, q, mine, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ)
    public WorkRequestResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('WORK_REQUEST_CREATE', 'WORK_REQUEST_UPDATE')")
    @Operation(summary = "Photo de la panne (PNG, JPEG, WebP ; 20 Mo ; 5 max)",
            description = "id (UUID v7) facultatif : un renvoi du même fichier répond 200 avec la photo existante.")
    public ResponseEntity<AttachmentResponse> addPhoto(@PathVariable UUID id, @RequestPart("file") MultipartFile file,
            @RequestParam(name = "id", required = false) UUID clientId) {
        Upload upload = service.addPhoto(id, file, clientId);
        if (upload.replayed()) {
            return ResponseEntity.ok(upload.attachment());
        }
        return ResponseEntity.created(URI.create("/api/work-requests/" + id + "/photos/" + upload.attachment().id()))
                .body(upload.attachment());
    }

    @GetMapping("/{id}/photos")
    @PreAuthorize(READ)
    public List<AttachmentResponse> photos(@PathVariable UUID id) {
        return service.photos(id);
    }

    @GetMapping("/{id}/photos/{attachmentId}/url")
    @PreAuthorize(READ)
    @Operation(summary = "URL de lecture signée, valable 10 minutes")
    public SignedUrl photoUrl(@PathVariable UUID id, @PathVariable UUID attachmentId) {
        return service.photoUrl(id, attachmentId);
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize(VALIDATE)
    public WorkRequestResponse accept(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request) {
        return service.accept(id, request);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize(VALIDATE)
    @Operation(summary = "Rejet motivé (le demandeur est notifié)")
    public WorkRequestResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectRequest request) {
        return service.reject(id, request);
    }

    @PostMapping("/{id}/convert")
    @PreAuthorize("hasAuthority('WORK_REQUEST_VALIDATE') and hasAuthority('WORK_ORDER_CREATE')")
    @Operation(summary = "Transformation en OT (une DI donne au plus un OT)")
    public WorkRequestResponse convert(@PathVariable UUID id, @Valid @RequestBody ConvertRequest request) {
        return service.convert(id, request);
    }
}
