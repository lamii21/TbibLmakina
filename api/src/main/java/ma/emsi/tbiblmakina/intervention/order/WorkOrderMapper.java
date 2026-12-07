package ma.emsi.tbiblmakina.intervention.order;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.AttachmentKind;
import ma.emsi.tbiblmakina.attachment.AttachmentRepository;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.AttachmentResponse;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.failurecode.FailureCodeRepository;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.AssigneeRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.EquipmentRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.FailureCodeRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LaborResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LockoutResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LockoutStepResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.PreventivePlanRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.StatusChangeResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.TaskProgress;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderDetail;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderSummary;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.Permission;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Construit les réponses OT (résumé pour les listes, détail pour la fiche). */
@Component
@RequiredArgsConstructor
public class WorkOrderMapper {

    private final WorkOrderAssignmentRepository assignmentRepository;
    private final WorkOrderStatusChangeRepository historyRepository;
    private final WorkOrderLaborRepository laborRepository;
    private final WorkOrderLockoutStepRepository lockoutStepRepository;
    private final AttachmentRepository attachmentRepository;
    private final FailureCodeRepository failureCodeRepository;
    private final UserDirectory userDirectory;
    private final JdbcTemplate jdbc;

    /** Résumés d'une page d'OT : affectations et noms chargés en deux requêtes. */
    public List<WorkOrderSummary> summaries(Collection<WorkOrder> workOrders) {
        if (workOrders.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = workOrders.stream().map(WorkOrder::getId).toList();
        Map<UUID, List<WorkOrderAssignment>> byOrder = new HashMap<>();
        assignmentRepository.findByWorkOrderIdIn(ids)
                .forEach(a -> byOrder.computeIfAbsent(a.getWorkOrderId(), k -> new ArrayList<>()).add(a));
        Map<UUID, PersonRef> people = userDirectory.resolve(
                byOrder.values().stream().flatMap(List::stream).map(WorkOrderAssignment::getTechnicianId).toList());
        UUID me = CurrentUser.id().orElse(null);
        return workOrders.stream()
                .map(wo -> summary(wo, byOrder.getOrDefault(wo.getId(), List.of()), people, me))
                .toList();
    }

    public WorkOrderSummary summary(WorkOrder workOrder) {
        return summaries(List.of(workOrder)).get(0);
    }

    private WorkOrderSummary summary(WorkOrder wo, List<WorkOrderAssignment> assignments, Map<UUID, PersonRef> people,
            UUID me) {
        boolean assigned = me != null && assignments.stream().anyMatch(a -> a.getTechnicianId().equals(me));
        List<AssigneeRef> assignees = assignments.stream()
                .sorted(Comparator.comparing(WorkOrderAssignment::isLead).reversed()
                        .thenComparing(a -> String.valueOf(UserDirectory.ref(people, a.getTechnicianId()).name())))
                .map(a -> new AssigneeRef(a.getTechnicianId(), UserDirectory.ref(people, a.getTechnicianId()).name(),
                        a.isLead()))
                .toList();
        Equipment e = wo.getEquipment();
        EquipmentRef equipment = new EquipmentRef(e.getId(), e.getCode(), e.getName(), e.getCriticality(),
                e.getStatus(), e.getArea() == null ? null : e.getArea().getName());
        return new WorkOrderSummary(wo.getId(), wo.getNumber(), wo.getTitle(), wo.getType(), wo.getPriority(),
                wo.getStatus(), equipment, wo.getPlannedStart(), wo.getDueAt(), wo.getEstimatedMinutes(), assignees,
                wo.isLotoRequired(), wo.isLockoutCompleted(), wo.getWorkRequestId(), wo.getDowntimeStart(),
                wo.getDowntimeEnd(), wo.getCreatedAt(), wo.getUpdatedAt(), wo.getVersion(),
                WorkOrderStateMachine.allowedTargets(wo.getStatus(), WorkOrderAccess.actor(assigned)));
    }

    public LockoutResponse lockout(WorkOrder wo) {
        List<WorkOrderLockoutStep> steps = lockoutStepRepository.findByWorkOrderIdOrderByPositionAsc(wo.getId());
        Set<UUID> ids = new HashSet<>();
        steps.forEach(s -> ids.add(s.getCheckedBy()));
        ids.add(wo.getLotoCompletedBy());
        Map<UUID, PersonRef> people = userDirectory.resolve(ids);
        return new LockoutResponse(wo.isLotoRequired(), wo.isLockoutCompleted(), wo.getLotoCompletedAt(),
                UserDirectory.ref(people, wo.getLotoCompletedBy()),
                attachmentRepository.existsByWorkOrderIdAndKind(wo.getId(), AttachmentKind.LOTO_PROOF),
                steps.stream().map(s -> new LockoutStepResponse(s.getId(), s.getPosition(), s.getLabelFr(),
                        s.getLabelAr(), UserDirectory.ref(people, s.getCheckedBy()), s.getCheckedAt())).toList());
    }

    public WorkOrderDetail detail(WorkOrder wo) {
        List<WorkOrderLabor> labor = laborRepository.findByWorkOrderIdOrderByStartedAtAsc(wo.getId());
        List<WorkOrderStatusChange> history = historyRepository.findByWorkOrderIdOrderByChangedAtAscCreatedAtAsc(wo.getId());
        Map<UUID, PersonRef> people = userDirectory.resolve(Stream.of(
                        labor.stream().map(WorkOrderLabor::getTechnicianId),
                        history.stream().map(WorkOrderStatusChange::getChangedBy),
                        Stream.of(wo.getCreatedBy(), wo.getClosedBy()))
                .flatMap(s -> s).toList());

        Map<UUID, FailureCodeRef> codes = new HashMap<>();
        failureCodeRepository.findAllById(Stream.of(wo.getSymptomCodeId(), wo.getCauseCodeId(), wo.getRemedyCodeId())
                        .filter(java.util.Objects::nonNull).toList())
                .forEach(f -> codes.put(f.getId(),
                        new FailureCodeRef(f.getId(), f.getType(), f.getCode(), f.getLabelFr(), f.getLabelAr())));

        Long downtimeMinutes = wo.getDowntimeStart() != null && wo.getDowntimeEnd() != null
                ? Duration.between(wo.getDowntimeStart(), wo.getDowntimeEnd()).toMinutes() : null;
        String requestNumber = wo.getWorkRequestId() == null ? null : jdbc.query(
                "SELECT number FROM work_requests WHERE id = ?", rs -> rs.next() ? rs.getString(1) : null,
                wo.getWorkRequestId());

        List<LaborResponse> laborResponses = labor.stream().map(l -> new LaborResponse(l.getId(),
                UserDirectory.ref(people, l.getTechnicianId()), l.getStartedAt(), l.getFinishedAt(), l.minutes(),
                l.getNotes())).toList();
        return new WorkOrderDetail(
                summary(wo),
                wo.getDescription(),
                List.copyOf(wo.getRequiredSkills()),
                wo.getActualStart(),
                wo.getActualEnd(),
                downtimeMinutes,
                codes.get(wo.getSymptomCodeId()),
                codes.get(wo.getCauseCodeId()),
                codes.get(wo.getRemedyCodeId()),
                wo.getActionReport(),
                CurrentUser.has(Permission.KPI_READ_ALL) ? wo.getExternalCost() : null,
                UserDirectory.ref(people, wo.getCreatedBy()),
                UserDirectory.ref(people, wo.getClosedBy()),
                wo.getClosedAt(),
                requestNumber,
                lockout(wo),
                laborResponses,
                laborResponses.stream().mapToLong(LaborResponse::minutes).sum(),
                attachmentRepository.findByWorkOrderIdOrderByCreatedAtAsc(wo.getId()).stream()
                        .map(AttachmentResponse::from).toList(),
                history.stream().map(h -> new StatusChangeResponse(h.getId(), h.getFromStatus(), h.getToStatus(),
                        UserDirectory.ref(people, h.getChangedBy()), h.getChangedAt(), h.getComment())).toList(),
                preventivePlan(wo),
                jdbc.queryForObject("""
                        SELECT count(*) AS total, count(*) FILTER (WHERE done) AS done,
                               count(*) FILTER (WHERE out_of_range) AS out_of_range
                        FROM work_order_tasks WHERE work_order_id = ? AND deleted_at IS NULL""",
                        (rs, i) -> new TaskProgress(rs.getLong("total"), rs.getLong("done"), rs.getLong("out_of_range")),
                        wo.getId()),
                wo.getMeterValueAtCompletion(),
                partsCost(wo));
    }

    /** Coût des pièces de l'OT (EF-33) : chaque sortie au PMP du moment, chaque retour au coût des sorties. */
    private java.math.BigDecimal partsCost(WorkOrder wo) {
        if (!CurrentUser.has(Permission.KPI_READ_ALL) && !CurrentUser.has(Permission.KPI_READ_STOCK)) {
            return null;
        }
        return jdbc.queryForObject("""
                SELECT ROUND(COALESCE(SUM(CASE type WHEN 'ISSUE' THEN 1 ELSE -1 END * quantity * unit_cost), 0), 2)
                FROM stock_movements
                WHERE work_order_id = ? AND type IN ('ISSUE', 'RETURN') AND deleted_at IS NULL""",
                java.math.BigDecimal.class, wo.getId());
    }

    private PreventivePlanRef preventivePlan(WorkOrder wo) {
        if (wo.getPreventivePlanId() == null) {
            return null;
        }
        // Le plan peut avoir été supprimé (logiquement) depuis : son nom reste affiché.
        String name = jdbc.query("SELECT name FROM preventive_plans WHERE id = ?",
                rs -> rs.next() ? rs.getString(1) : null, wo.getPreventivePlanId());
        return new PreventivePlanRef(wo.getPreventivePlanId(), name);
    }
}
