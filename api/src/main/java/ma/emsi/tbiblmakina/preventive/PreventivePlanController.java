package ma.emsi.tbiblmakina.preventive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.preventive.PlanQueries.WorkOrderRef;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.GenerationResponse;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanDetail;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanRequest;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanSummary;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Plans préventifs et gammes (EF-20, EF-21, EF-23). Lecture : PREVENTIVE_READ ; écriture : PREVENTIVE_WRITE. */
@RestController
@RequiredArgsConstructor
@Tag(name = "Préventif — plans")
public class PreventivePlanController {

    private final PreventivePlanService planService;
    private final PreventiveGenerator generator;

    @GetMapping("/api/preventive-plans")
    @PreAuthorize("hasAuthority('PREVENTIVE_READ')")
    @Operation(summary = "Plans paginés (tri : name, nextDueDate, createdAt, updatedAt ; défaut nextDueDate,asc)")
    public PageResponse<PlanSummary> search(@RequestParam(required = false) UUID equipmentId,
            @RequestParam(required = false) TriggerType triggerType, @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean overdue, @RequestParam(required = false) String q,
            @ParameterObject Pageable pageable) {
        return planService.search(new PreventivePlanService.Filter(equipmentId, triggerType, active, overdue, q),
                pageable);
    }

    @GetMapping("/api/equipment/{equipmentId}/preventive-plans")
    @PreAuthorize("hasAuthority('PREVENTIVE_READ')")
    @Operation(summary = "Plans d'un équipement avec prochaine échéance (onglet « Préventif »)")
    public List<PlanSummary> forEquipment(@PathVariable UUID equipmentId) {
        return planService.forEquipment(equipmentId);
    }

    @GetMapping("/api/preventive-plans/{id}")
    @PreAuthorize("hasAuthority('PREVENTIVE_READ')")
    public PlanDetail get(@PathVariable UUID id) {
        return planService.get(id);
    }

    @GetMapping("/api/preventive-plans/{id}/work-orders")
    @PreAuthorize("hasAuthority('PREVENTIVE_READ')")
    @Operation(summary = "OT générés par le plan (historique des réalisations), du plus récent au plus ancien")
    public List<WorkOrderRef> workOrders(@PathVariable UUID id) {
        return planService.workOrders(id);
    }

    @PostMapping("/api/preventive-plans")
    @PreAuthorize("hasAuthority('PREVENTIVE_WRITE')")
    @Operation(summary = "Création d'un plan et de sa gamme (idempotente si l'id est fourni)")
    public ResponseEntity<PlanDetail> create(@Valid @RequestBody PlanRequest request) {
        PlanDetail created = planService.create(request);
        return ResponseEntity.created(URI.create("/api/preventive-plans/" + created.summary().id())).body(created);
    }

    @PutMapping("/api/preventive-plans/{id}")
    @PreAuthorize("hasAuthority('PREVENTIVE_WRITE')")
    @Operation(summary = "Mise à jour complète du plan et de sa gamme (version obligatoire)")
    public PlanDetail update(@PathVariable UUID id, @Valid @RequestBody PlanRequest request) {
        return planService.update(id, request);
    }

    @PostMapping("/api/preventive-plans/{id}/generate")
    @PreAuthorize("hasAuthority('PREVENTIVE_WRITE')")
    @Operation(summary = "Générer maintenant l'OT du plan (EF-22)",
            description = "201 avec l'OT créé ; 200 avec l'OT déjà ouvert : jamais deux OT ouverts pour un plan.")
    public ResponseEntity<GenerationResponse> generate(@PathVariable UUID id) {
        PreventiveGenerator.Outcome outcome = generator.generateNow(id);
        GenerationResponse body = new GenerationResponse(outcome.created(), outcome.workOrder());
        return outcome.created()
                ? ResponseEntity.created(URI.create("/api/work-orders/" + outcome.workOrder().id())).body(body)
                : ResponseEntity.ok(body);
    }

    @DeleteMapping("/api/preventive-plans/{id}")
    @PreAuthorize("hasAuthority('PREVENTIVE_WRITE')")
    @Operation(summary = "Suppression logique (409 RESOURCE_IN_USE si un OT du plan est ouvert)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        planService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
