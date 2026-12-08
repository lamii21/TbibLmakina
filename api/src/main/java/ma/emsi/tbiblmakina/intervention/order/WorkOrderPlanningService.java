package ma.emsi.tbiblmakina.intervention.order;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.intervention.InterventionNumbers;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.AssignmentRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.ScheduleRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.TechnicianResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.TechnicianWorkload;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderDetail;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkloadDay;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkloadResponse;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Affectation, planning par glisser-déposer et charge par technicien (EF-13, EF-17). */
@Service
@RequiredArgsConstructor
public class WorkOrderPlanningService {

    static final int MAX_WORKLOAD_DAYS = 62;

    private static final String WORKLOAD = """
            SELECT a.technician_id, (wo.planned_start AT TIME ZONE ?)::date AS day,
                   count(*) AS orders, coalesce(sum(wo.estimated_minutes), 0) AS minutes
            FROM work_order_assignments a
            JOIN work_orders wo ON wo.id = a.work_order_id
            WHERE a.deleted_at IS NULL AND wo.deleted_at IS NULL AND wo.status <> 'CANCELLED'
              AND wo.planned_start >= ? AND wo.planned_start < ?
            GROUP BY a.technician_id, day
            """;

    private final WorkOrderService workOrderService;
    private final WorkOrderAccess access;
    private final WorkOrderMapper mapper;
    private final WorkOrderRepository workOrderRepository;
    private final UserRepository userRepository;
    private final InterventionNumbers numbers;
    private final AuditService auditService;
    private final JdbcTemplate jdbc;
    private final EntityManager entityManager;
    private final Clock clock;

    @Transactional
    public WorkOrderDetail assign(UUID id, AssignmentRequest r) {
        WorkOrder wo = access.readable(id);
        workOrderService.requireManage(wo);
        ApiException.checkVersion(r.version(), wo.getVersion());
        WorkOrderService.requireEditable(wo);
        if (r.technicianIds().isEmpty() && wo.getStatus() != WorkOrderStatus.NEW) {
            throw WorkOrderService.precondition(WorkOrderStateMachine.Precondition.ASSIGNEE_REQUIRED, "A planned work order keeps at least one technician");
        }
        workOrderService.replaceAssignments(wo, r.technicianIds(), r.leadTechnicianId());
        touch(wo);
        auditService.record("WorkOrder", id, AuditAction.UPDATE, Map.of("technicianIds", r.technicianIds()));
        workOrderRepository.flush();
        return mapper.detail(wo);
    }

    /**
     * Glisser-déposer du planning : nouvelle date (et techniciens). Un OT NEW qui a désormais une
     * date et un technicien passe PLANNED.
     */
    @Transactional
    public WorkOrderDetail schedule(UUID id, ScheduleRequest r) {
        WorkOrder wo = access.readable(id);
        workOrderService.requireManage(wo);
        ApiException.checkVersion(r.version(), wo.getVersion());
        WorkOrderService.requireEditable(wo);
        if (wo.getStatus() == WorkOrderStatus.DONE) {
            throw ApiException.conflict(ErrorCodes.WORK_ORDER_NOT_EDITABLE, "A finished work order cannot be rescheduled");
        }
        wo.setPlannedStart(r.plannedStart());
        if (r.technicianIds() != null) {
            if (r.technicianIds().isEmpty() && wo.getStatus() != WorkOrderStatus.NEW) {
                throw WorkOrderService.precondition(WorkOrderStateMachine.Precondition.ASSIGNEE_REQUIRED,
                        "A planned work order keeps at least one technician");
            }
            workOrderService.replaceAssignments(wo, r.technicianIds(), null);
        }
        touch(wo);
        if (wo.getStatus() == WorkOrderStatus.NEW && !workOrderService.assignmentsOf(wo).isEmpty()) {
            workOrderService.apply(wo, WorkOrderStatus.PLANNED, null, CurrentUser.requireId(), clock.instant());
        }
        auditService.record("WorkOrder", id, AuditAction.UPDATE, Map.of("plannedStart", r.plannedStart()));
        workOrderRepository.flush();
        return mapper.detail(wo);
    }

    /** Techniciens actifs (listes d'affectation du responsable). */
    @Transactional(readOnly = true)
    public List<TechnicianResponse> technicians() {
        return userRepository.findActiveWithRole(RoleCode.TECHNICIAN).stream()
                .sorted(Comparator.comparing(User::getLastName).thenComparing(User::getFirstName))
                .map(u -> new TechnicianResponse(u.getId(), u.fullName(), u.getSite() == null ? null : u.getSite().getCode()))
                .toList();
    }

    /**
     * Charge par technicien et par jour : nombre d'OT et minutes estimées, jour = date prévue dans
     * le fuseau de l'organisation. Les OT annulés ne comptent pas. Intervalle [from, to] inclusif.
     */
    @Transactional(readOnly = true)
    public WorkloadResponse workload(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_WORKLOAD_DAYS) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                    "The period must contain between 1 and " + MAX_WORKLOAD_DAYS + " days");
        }
        ZoneId zone = numbers.organizationZone();
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(zone).toInstant();
        Map<UUID, List<WorkloadDay>> days = new HashMap<>();
        jdbc.query(WORKLOAD, rs -> {
            UUID tech = rs.getObject("technician_id", UUID.class);
            Date day = rs.getDate("day");
            days.computeIfAbsent(tech, k -> new ArrayList<>())
                    .add(new WorkloadDay(day.toLocalDate(), rs.getInt("orders"), rs.getLong("minutes")));
        }, zone.getId(), Timestamp.from(start), Timestamp.from(end));

        List<TechnicianWorkload> technicians = technicians().stream()
                .map(t -> new TechnicianWorkload(t.id(), t.name(), t.siteCode(), days.getOrDefault(t.id(), List.of())
                        .stream().sorted(Comparator.comparing(WorkloadDay::date)).toList()))
                .toList();
        return new WorkloadResponse(from, to, zone.getId(), technicians);
    }

    /** Une affectation modifie l'OT : sa version augmente (verrouillage optimiste du Kanban/planning). */
    private void touch(WorkOrder wo) {
        entityManager.lock(wo, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
    }
}
