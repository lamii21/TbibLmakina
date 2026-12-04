package ma.emsi.tbiblmakina.intervention.order;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.StatusChangeResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.TransitionRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderCreateRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderDetail;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderSummary;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderUpdateRequest;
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
 * Ordres de travail (EF-12 à EF-16). Un technicien ne voit et ne modifie que les OT qui lui sont
 * affectés (règle appliquée par le service, 404 sinon).
 */
@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
@Tag(name = "Interventions — ordres de travail")
public class WorkOrderController {

    static final String READ = "hasAnyAuthority('WORK_ORDER_READ_ALL', 'WORK_ORDER_READ_ASSIGNED')";
    static final String WRITE =
            "hasAnyAuthority('WORK_ORDER_UPDATE_ALL', 'WORK_ORDER_UPDATE_ASSIGNED', 'WORK_ORDER_VALIDATE')";

    private final WorkOrderService service;

    @GetMapping
    @PreAuthorize(READ)
    @Operation(summary = "Liste paginée et filtrée (tri : number, createdAt, updatedAt, plannedStart, dueAt, "
            + "priority, status, title)",
            description = "plannedFrom/plannedTo : fenêtre [from, to[ sur la date prévue ; unscheduled=true : sans date.")
    public PageResponse<WorkOrderSummary> search(
            @RequestParam(required = false) Set<WorkOrderStatus> status,
            @RequestParam(required = false) UUID equipmentId,
            @RequestParam(required = false) UUID technicianId,
            @RequestParam(required = false) Set<Priority> priority,
            @RequestParam(required = false) Set<WorkOrderType> type,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Instant plannedFrom,
            @RequestParam(required = false) Instant plannedTo,
            @RequestParam(required = false) Boolean unscheduled,
            @RequestParam(required = false) UUID workRequestId,
            @ParameterObject Pageable pageable) {
        return service.search(new WorkOrderSpecifications.Filter(status, equipmentId, technicianId, priority, type, q,
                plannedFrom, plannedTo, unscheduled, workRequestId), pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ)
    @Operation(summary = "Fiche OT : rapport, temps, photos, consignation, historique des statuts")
    public WorkOrderDetail get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('WORK_ORDER_CREATE')")
    @Operation(summary = "Création directe d'un OT (sans DI)",
            description = "Avec au moins un technicien et une date prévue, l'OT est créé au statut PLANNED.")
    public ResponseEntity<WorkOrderDetail> create(@Valid @RequestBody WorkOrderCreateRequest request) {
        WorkOrderDetail created = service.create(request);
        return ResponseEntity.created(URI.create("/api/work-orders/" + created.summary().id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('WORK_ORDER_UPDATE_ALL')")
    public WorkOrderDetail update(@PathVariable UUID id, @Valid @RequestBody WorkOrderUpdateRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/transitions")
    @PreAuthorize(WRITE)
    @Operation(summary = "Changement de statut (machine à états, ADR 0009)",
            description = "409 INVALID_TRANSITION si la transition n'existe pas ; 422 LOCKOUT_REQUIRED si la consignation "
                    + "d'un équipement critique n'est pas faite ; 422 TRANSITION_PRECONDITION_FAILED (reason) sinon.")
    public WorkOrderDetail transition(@PathVariable UUID id, @Valid @RequestBody TransitionRequest request) {
        return service.transition(id, request);
    }

    @GetMapping("/{id}/status-history")
    @PreAuthorize(READ)
    public List<StatusChangeResponse> statusHistory(@PathVariable UUID id) {
        return service.statusHistory(id);
    }
}
