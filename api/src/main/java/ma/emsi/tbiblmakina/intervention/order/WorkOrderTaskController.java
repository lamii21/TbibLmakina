package ma.emsi.tbiblmakina.intervention.order;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderTaskService.TaskResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderTaskService.TaskUpdateRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderTaskService.TaskWorkRequestRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestResponse;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Gamme opératoire d'un OT préventif (EF-23). */
@RestController
@RequestMapping("/api/work-orders/{id}/tasks")
@RequiredArgsConstructor
@Tag(name = "Interventions — gamme opératoire")
public class WorkOrderTaskController {

    private static final String READ = "hasAnyAuthority('WORK_ORDER_READ_ALL', 'WORK_ORDER_READ_ASSIGNED')";
    private static final String EXECUTE = "hasAnyAuthority('WORK_ORDER_UPDATE_ALL', 'WORK_ORDER_UPDATE_ASSIGNED')";

    private final WorkOrderTaskService service;

    @GetMapping
    @PreAuthorize(READ)
    public List<TaskResponse> list(@PathVariable UUID id) {
        return service.list(id);
    }

    @PutMapping("/{taskId}")
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Saisie d'une étape : case cochée (CHECK) ou valeur mesurée (MEASURE), commentaire",
            description = "Pendant l'intervention (IN_PROGRESS, WAITING_PARTS) ; hors seuil : outOfRange = true.")
    public TaskResponse update(@PathVariable UUID id, @PathVariable UUID taskId,
            @Valid @RequestBody TaskUpdateRequest request) {
        return service.update(id, taskId, request);
    }

    @PostMapping(value = "/{taskId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(EXECUTE)
    @Operation(summary = "Photo d'une étape PHOTO (PNG, JPEG ou WebP, 20 Mo au plus)",
            description = "id (UUID v7) facultatif : un renvoi du même fichier ne crée pas de seconde photo.")
    public TaskResponse photo(@PathVariable UUID id, @PathVariable UUID taskId,
            @RequestParam("file") MultipartFile file, @RequestParam(name = "id", required = false) UUID clientId) {
        return service.photo(id, taskId, file, clientId);
    }

    @PostMapping("/{taskId}/work-request")
    @PreAuthorize("hasAnyAuthority('WORK_REQUEST_CREATE', 'WORK_REQUEST_VALIDATE')")
    @Operation(summary = "Créer une DI depuis l'étape (valeur hors seuil, anomalie), au plus une par étape")
    public ResponseEntity<WorkRequestResponse> workRequest(@PathVariable UUID id, @PathVariable UUID taskId,
            @Valid @RequestBody TaskWorkRequestRequest request) {
        WorkRequestResponse created = service.createWorkRequest(id, taskId, request);
        return ResponseEntity.created(URI.create("/api/work-requests/" + created.id())).body(created);
    }
}
