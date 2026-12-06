package ma.emsi.tbiblmakina.alert;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.alert.AlertService.AlertResponse;
import ma.emsi.tbiblmakina.alert.AlertService.AlertSummary;
import ma.emsi.tbiblmakina.alert.AlertService.AlertWorkRequestRequest;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Alertes de seuil (EI-15) : droits des DI, sans nouvelle permission (ADR 0011). */
@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
@Tag(name = "Alertes de seuil")
public class AlertController {

    private static final String READ = "hasAuthority('WORK_REQUEST_READ_ALL')";

    private final AlertService service;

    @GetMapping
    @PreAuthorize(READ)
    @Operation(summary = "Alertes paginées (tri : raisedAt, lastValueAt, status ; défaut raisedAt,desc)",
            description = "Filtres : status (plusieurs possibles, ex. NEW,ACKNOWLEDGED), equipmentId, siteId.")
    public PageResponse<AlertResponse> search(@RequestParam(required = false) List<AlertStatus> status,
            @RequestParam(required = false) UUID equipmentId, @RequestParam(required = false) UUID siteId,
            @ParameterObject Pageable pageable) {
        return service.search(new AlertService.Filter(status, equipmentId, siteId), pageable);
    }

    @GetMapping("/summary")
    @PreAuthorize(READ)
    @Operation(summary = "Nombre d'alertes nouvelles et prises en compte (badge de la cloche)")
    public AlertSummary summary() {
        return service.summary();
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ)
    public AlertResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize("hasAuthority('WORK_REQUEST_VALIDATE')")
    @Operation(summary = "Prendre en compte une alerte NEW (résolue aussitôt si la valeur est revenue dans les seuils)")
    public AlertResponse acknowledge(@PathVariable UUID id) {
        return service.acknowledge(id);
    }

    @PostMapping("/{id}/work-request")
    @PreAuthorize(READ + " and hasAnyAuthority('WORK_REQUEST_CREATE', 'WORK_REQUEST_VALIDATE')")
    @Operation(summary = "Créer une DI depuis l'alerte (source IOT), au plus une",
            description = "Il faut voir les alertes et pouvoir créer une DI : technicien et responsable.")
    public ResponseEntity<WorkRequestResponse> workRequest(@PathVariable UUID id,
            @Valid @RequestBody AlertWorkRequestRequest request) {
        WorkRequestResponse created = service.createWorkRequest(id, request);
        return ResponseEntity.created(URI.create("/api/work-requests/" + created.id())).body(created);
    }
}
