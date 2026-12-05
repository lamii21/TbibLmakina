package ma.emsi.tbiblmakina.intervention.order;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.AssignmentRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.ScheduleRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.TechnicianResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderDetail;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkloadResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Affectation, planning (glisser-déposer) et charge des techniciens (EF-13, EF-17). */
@RestController
@RequiredArgsConstructor
@Tag(name = "Interventions — planning")
public class WorkOrderPlanningController {

    private final WorkOrderPlanningService service;

    @PutMapping("/api/work-orders/{id}/assignments")
    @PreAuthorize("hasAuthority('WORK_ORDER_UPDATE_ALL')")
    @Operation(summary = "Remplace les techniciens affectés (les nouveaux sont notifiés)")
    public WorkOrderDetail assign(@PathVariable UUID id, @Valid @RequestBody AssignmentRequest request) {
        return service.assign(id, request);
    }

    @PutMapping("/api/work-orders/{id}/schedule")
    @PreAuthorize("hasAuthority('WORK_ORDER_UPDATE_ALL')")
    @Operation(summary = "Nouvelle date prévue (et techniciens) ; un OT NEW complet passe PLANNED")
    public WorkOrderDetail schedule(@PathVariable UUID id, @Valid @RequestBody ScheduleRequest request) {
        return service.schedule(id, request);
    }

    @GetMapping("/api/work-orders/workload")
    @PreAuthorize("hasAuthority('WORK_ORDER_READ_ALL')")
    @Operation(summary = "Charge par technicien et par jour sur [from, to] (62 jours max, fuseau de l'organisation)")
    public WorkloadResponse workload(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.workload(from, to);
    }

    @GetMapping("/api/technicians")
    @PreAuthorize("hasAnyAuthority('WORK_ORDER_UPDATE_ALL', 'WORK_ORDER_READ_ALL')")
    @Operation(summary = "Techniciens actifs (affectation, planning)")
    public List<TechnicianResponse> technicians() {
        return service.technicians();
    }
}
