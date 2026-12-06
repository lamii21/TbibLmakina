package ma.emsi.tbiblmakina.preventive;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.order.TaskType;
import ma.emsi.tbiblmakina.meter.Meter;
import ma.emsi.tbiblmakina.meter.MeterKind;
import ma.emsi.tbiblmakina.meter.MeterRepository;
import ma.emsi.tbiblmakina.organization.OrganizationTime;
import ma.emsi.tbiblmakina.preventive.PlanQueries.MeterRef;
import ma.emsi.tbiblmakina.preventive.PlanQueries.WorkOrderRef;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanDetail;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanRequest;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanSummary;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanTaskRequest;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.PlanTaskResponse;
import ma.emsi.tbiblmakina.preventive.PreventiveDtos.ScheduleView;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.LastCompletion;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.MeterState;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Plans préventifs et gammes opératoires (EF-20, EF-21, EF-23) ; échéances : ADR 0010. */
@Service
@RequiredArgsConstructor
public class PreventivePlanService {

    static final Set<String> SORTABLE = Set.of("name", "nextDueDate", "createdAt", "updatedAt");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "nextDueDate");
    private static final int POSITION_OFFSET = 100_000;

    private final PreventivePlanRepository planRepository;
    private final PlanTaskRepository taskRepository;
    private final PlanQueries queries;
    private final EquipmentRepository equipmentRepository;
    private final MeterRepository meterRepository;
    private final UserRepository userRepository;
    private final UserDirectory userDirectory;
    private final OrganizationTime organizationTime;
    private final AuditService auditService;
    private final Clock clock;

    /** Filtres de la liste des plans. {@code overdue} s'appuie sur le cache de l'échéance. */
    public record Filter(UUID equipmentId, TriggerType triggerType, Boolean active, Boolean overdue, String q) {
    }

    // ---- Lecture ----

    @Transactional(readOnly = true)
    public PageResponse<PlanSummary> search(Filter filter, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        Page<PreventivePlan> result = planRepository.findAll(specification(filter, organizationTime.today()), page);
        List<PlanSummary> content = summaries(result.getContent());
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), PageResponse.from(result, x -> x).sort());
    }

    @Transactional(readOnly = true)
    public List<PlanSummary> forEquipment(UUID equipmentId) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw ApiException.notFound("Equipment", equipmentId);
        }
        return summaries(planRepository.findByEquipmentIdOrderByNameAsc(equipmentId));
    }

    @Transactional(readOnly = true)
    public PlanDetail get(UUID id) {
        return detail(find(id));
    }

    @Transactional(readOnly = true)
    public List<WorkOrderRef> workOrders(UUID id) {
        find(id);
        return queries.workOrdersOf(id, 100);
    }

    // ---- Écriture ----

    @Transactional
    public PlanDetail create(PlanRequest r) {
        if (r.id() != null && planRepository.existsById(r.id())) {
            return detail(find(r.id())); // création idempotente
        }
        if (!equipmentRepository.existsById(r.equipmentId())) {
            throw ApiException.notFound("Equipment", r.equipmentId());
        }
        Meter meter = validate(r);
        LocalDate startDate = r.startDate() != null ? r.startDate() : organizationTime.today();
        PreventivePlan plan = new PreventivePlan(r.equipmentId(), r.name().trim(), r.triggerType(), startDate);
        if (r.id() != null) {
            plan.assignId(r.id());
        }
        apply(plan, r, meter);
        planRepository.saveAndFlush(plan);
        replaceTasks(plan, r.tasks() == null ? List.of() : r.tasks());
        refreshSchedule(plan);
        auditService.record("PreventivePlan", plan.getId(), AuditAction.CREATE, auditMap(plan));
        return detail(plan);
    }

    @Transactional
    public PlanDetail update(UUID id, PlanRequest r) {
        PreventivePlan plan = find(id);
        if (r.version() == null) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "version is required for an update");
        }
        ApiException.checkVersion(r.version(), plan.getVersion());
        if (!plan.getEquipmentId().equals(r.equipmentId())) {
            throw invalid("equipmentId", "The equipment of a plan cannot change", "Immutable");
        }
        Meter meter = validate(r);
        plan.setName(r.name().trim());
        plan.setTriggerType(r.triggerType());
        if (r.startDate() != null) {
            plan.setStartDate(r.startDate());
        }
        apply(plan, r, meter);
        planRepository.flush();
        replaceTasks(plan, r.tasks() == null ? List.of() : r.tasks());
        refreshSchedule(plan);
        auditService.record("PreventivePlan", id, AuditAction.UPDATE, auditMap(plan));
        planRepository.flush();
        return detail(plan);
    }

    /** Suppression logique, refusée tant qu'un OT préventif du plan est ouvert. */
    @Transactional
    public void delete(UUID id) {
        PreventivePlan plan = find(id);
        if (queries.openWorkOrder(id).isPresent()) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE,
                    "Close or cancel the open work order of this plan before deleting it");
        }
        Instant now = clock.instant();
        taskRepository.findByPlanIdOrderByPositionAsc(id).forEach(t -> t.markDeleted(now));
        plan.markDeleted(now);
        auditService.record("PreventivePlan", id, AuditAction.DELETE, Map.of("name", plan.getName()));
    }

    // ---- Échéance ----

    /** Calcule l'échéance du plan à partir de ses réalisations et de son compteur. */
    @Transactional(readOnly = true)
    public PreventiveSchedule.Result schedule(PreventivePlan plan) {
        ZoneId zone = organizationTime.zone();
        MeterState meter = meterState(plan);
        return PreventiveSchedule.compute(plan.rule(), queries.lastCompletion(plan.getId(), zone), meter,
                organizationTime.today());
    }

    /** Recalcule et met en cache l'échéance (après une modification, une génération ou une réalisation). */
    @Transactional
    public PreventiveSchedule.Result refreshSchedule(PreventivePlan plan) {
        PreventiveSchedule.Result result = schedule(plan);
        plan.cacheSchedule(result);
        return result;
    }

    MeterState meterState(PreventivePlan plan) {
        if (!plan.getTriggerType().usesMeter() || plan.getMeterId() == null) {
            return MeterState.NONE;
        }
        MeterRef meter = queries.meters(List.of(plan.getMeterId())).get(plan.getMeterId());
        return queries.meterState(meter, clock.instant());
    }

    // ---- Validation ----

    /** Règles croisées du plan ; renvoie le compteur pour un plan par compteur ou mixte. */
    private Meter validate(PlanRequest r) {
        Meter meter = null;
        if (r.triggerType().usesCalendar()) {
            if (r.intervalValue() == null) {
                throw invalid("intervalValue", "A calendar plan needs an interval", "NotNull");
            }
            if (r.intervalUnit() == null) {
                throw invalid("intervalUnit", "A calendar plan needs an interval unit", "NotNull");
            }
        }
        if (r.triggerType().usesMeter()) {
            if (r.meterId() == null) {
                throw invalid("meterId", "A meter plan needs a meter", "NotNull");
            }
            if (r.meterInterval() == null) {
                throw invalid("meterInterval", "A meter plan needs a meter interval", "NotNull");
            }
            meter = meterRepository.findById(r.meterId())
                    .orElseThrow(() -> ApiException.notFound("Meter", r.meterId()));
            if (!meter.getEquipmentId().equals(r.equipmentId()) || meter.getKind() != MeterKind.COUNTER) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.PLAN_METER_INVALID,
                        "The meter must be a COUNTER of the same equipment", Map.of("meterId", r.meterId()));
            }
        }
        if (r.defaultTechnicianId() != null) {
            User technician = userRepository.findById(r.defaultTechnicianId()).orElse(null);
            if (technician == null || !technician.isActive() || !technician.hasRole(RoleCode.TECHNICIAN)) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.INVALID_ASSIGNEE,
                        "Not an active technician: " + r.defaultTechnicianId(),
                        Map.of("technicianId", r.defaultTechnicianId()));
            }
        }
        List<PlanTaskRequest> tasks = r.tasks() == null ? List.of() : r.tasks();
        for (int i = 0; i < tasks.size(); i++) {
            PlanTaskRequest t = tasks.get(i);
            String prefix = "tasks[" + i + "].";
            if (t.type() == TaskType.MEASURE) {
                if (t.minValue() != null && t.maxValue() != null && t.minValue().compareTo(t.maxValue()) > 0) {
                    throw invalid(prefix + "minValue", "minValue must be lower than or equal to maxValue", "Range");
                }
            } else if ((t.unit() != null && !t.unit().isBlank()) || t.minValue() != null || t.maxValue() != null) {
                throw invalid(prefix + "type", "Only a MEASURE step has a unit and thresholds", "MeasureOnly");
            }
        }
        long distinctIds = tasks.stream().map(PlanTaskRequest::id).filter(Objects::nonNull).distinct().count();
        if (distinctIds != tasks.stream().map(PlanTaskRequest::id).filter(Objects::nonNull).count()) {
            throw invalid("tasks", "A step appears twice", "Unique");
        }
        return meter;
    }

    private void apply(PreventivePlan plan, PlanRequest r, Meter meter) {
        plan.setDescription(blankToNull(r.description()));
        boolean calendar = r.triggerType().usesCalendar();
        plan.setIntervalValue(calendar ? r.intervalValue() : null);
        plan.setIntervalUnit(calendar ? r.intervalUnit() : null);
        plan.setMeterId(meter == null ? null : meter.getId());
        plan.setMeterInterval(meter == null ? null : r.meterInterval());
        if (meter == null) {
            plan.setMeterStartValue(null);
        } else if (r.meterStartValue() != null) {
            plan.setMeterStartValue(r.meterStartValue());
        } else if (plan.getMeterStartValue() == null) {
            plan.setMeterStartValue(meter.getCurrentValue() == null ? BigDecimal.ZERO : meter.getCurrentValue());
        }
        plan.setLeadTimeDays(r.leadTimeDays() == null ? 0 : r.leadTimeDays());
        plan.setDefaultPriority(r.priority() == null ? Priority.MEDIUM : r.priority());
        plan.setEstimatedMinutes(r.estimatedMinutes());
        plan.setRequiredSkills(r.requiredSkills() == null ? new ArrayList<>()
                : r.requiredSkills().stream().map(String::trim).distinct().collect(Collectors.toCollection(ArrayList::new)));
        plan.setDefaultTechnicianId(r.defaultTechnicianId());
        plan.setActive(r.active() == null || r.active());
    }

    /**
     * Remplace la gamme dans l'ordre donné. Les étapes citées par leur id sont mises à jour, les
     * autres créées, les absentes supprimées logiquement. Deux passes : l'index unique
     * (plan, position) doit voir les positions libérées avant les nouvelles.
     */
    private void replaceTasks(PreventivePlan plan, List<PlanTaskRequest> requested) {
        Instant now = clock.instant();
        Map<UUID, PlanTask> existing = new HashMap<>();
        taskRepository.findByPlanIdOrderByPositionAsc(plan.getId()).forEach(t -> existing.put(t.getId(), t));
        Set<UUID> kept = requested.stream().map(PlanTaskRequest::id).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        for (PlanTask task : existing.values()) {
            if (kept.contains(task.getId())) {
                task.setPosition(task.getPosition() + POSITION_OFFSET);
            } else {
                task.markDeleted(now);
            }
        }
        taskRepository.flush();
        for (int position = 0; position < requested.size(); position++) {
            PlanTaskRequest r = requested.get(position);
            PlanTask task = r.id() == null ? null : existing.get(r.id());
            if (task == null) {
                task = new PlanTask(plan.getId(), position, r.label().trim(), r.type());
                if (r.id() != null) {
                    if (taskRepository.existsById(r.id())) {
                        throw invalid("tasks[" + position + "].id", "This step belongs to another plan", "Exists");
                    }
                    task.assignId(r.id());
                }
            }
            task.setPosition(position);
            task.setLabel(r.label().trim());
            task.setTaskType(r.type());
            boolean measure = r.type() == TaskType.MEASURE;
            task.setUnit(measure ? blankToNull(r.unit()) : null);
            task.setMinValue(measure ? r.minValue() : null);
            task.setMaxValue(measure ? r.maxValue() : null);
            taskRepository.save(task);
        }
        taskRepository.flush();
    }

    // ---- Réponses ----

    private List<PlanSummary> summaries(List<PreventivePlan> plans) {
        if (plans.isEmpty()) {
            return List.of();
        }
        ZoneId zone = organizationTime.zone();
        LocalDate today = organizationTime.today();
        Instant now = clock.instant();
        List<UUID> ids = plans.stream().map(PreventivePlan::getId).toList();
        Map<UUID, LastCompletion> completions = queries.lastCompletions(ids, zone);
        Map<UUID, WorkOrderRef> open = queries.openWorkOrders(ids);
        var equipment = queries.equipment(plans.stream().map(PreventivePlan::getEquipmentId).distinct().toList());
        Map<UUID, MeterRef> meters = queries.meters(plans.stream().map(PreventivePlan::getMeterId)
                .filter(Objects::nonNull).distinct().toList());
        Map<UUID, PersonRef> people = userDirectory.resolve(plans.stream()
                .map(PreventivePlan::getDefaultTechnicianId).toList());
        Map<UUID, Long> taskCounts = taskRepository.findByPlanIdInOrderByPositionAsc(ids).stream()
                .collect(Collectors.groupingBy(PlanTask::getPlanId, Collectors.counting()));

        Map<UUID, MeterState> meterStates = new HashMap<>();
        List<PlanSummary> result = new ArrayList<>();
        for (PreventivePlan plan : plans) {
            MeterRef meter = plan.getMeterId() == null ? null : meters.get(plan.getMeterId());
            MeterState state = !plan.getTriggerType().usesMeter() || meter == null ? MeterState.NONE
                    : meterStates.computeIfAbsent(meter.id(), k -> queries.meterState(meter, now));
            LastCompletion last = completions.getOrDefault(plan.getId(), LastCompletion.NONE);
            PreventiveSchedule.Result schedule = PreventiveSchedule.compute(plan.rule(), last, state, today);
            result.add(new PlanSummary(plan.getId(), equipment.get(plan.getEquipmentId()), plan.getName(),
                    plan.getTriggerType(), plan.getIntervalValue(), plan.getIntervalUnit(), meter,
                    plan.getMeterInterval(), plan.getLeadTimeDays(), plan.getDefaultPriority(),
                    plan.getEstimatedMinutes(), UserDirectory.ref(people, plan.getDefaultTechnicianId()),
                    plan.isActive(), taskCounts.getOrDefault(plan.getId(), 0L).intValue(),
                    view(schedule, last, state, open.containsKey(plan.getId())), open.get(plan.getId()),
                    plan.getLastGeneratedAt(), plan.getVersion()));
        }
        return result;
    }

    private PlanDetail detail(PreventivePlan plan) {
        PlanSummary summary = summaries(List.of(plan)).get(0);
        List<PlanTaskResponse> tasks = taskRepository.findByPlanIdOrderByPositionAsc(plan.getId()).stream()
                .map(PlanTaskResponse::from).toList();
        return new PlanDetail(summary, plan.getDescription(), List.copyOf(plan.getRequiredSkills()),
                plan.getStartDate(), plan.getMeterStartValue(), tasks, plan.getCreatedAt(), plan.getUpdatedAt());
    }

    /** Un plan qui a déjà un OT ouvert n'en génère pas d'autre : dueNow est faux. */
    static ScheduleView view(PreventiveSchedule.Result s, LastCompletion last, MeterState meter, boolean hasOpen) {
        return new ScheduleView(last.date(), last.meterValue(), s.nextDueDate(), s.nextDueMeterValue(),
                s.projectedMeterDueDate(), s.effectiveDueDate(), meter.ratePerDay(), s.overdueDays(),
                s.overdueMeterUnits(), s.overdue(), s.due() && !hasOpen, s.reason());
    }

    private static Specification<PreventivePlan> specification(Filter f, LocalDate today) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (f.equipmentId() != null) {
                predicates.add(cb.equal(root.get("equipmentId"), f.equipmentId()));
            }
            if (f.triggerType() != null) {
                predicates.add(cb.equal(root.get("triggerType"), f.triggerType()));
            }
            if (f.active() != null) {
                predicates.add(cb.equal(root.get("active"), f.active()));
            }
            if (f.q() != null && !f.q().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + f.q().trim().toLowerCase() + "%"));
            }
            if (f.overdue() != null) {
                Subquery<UUID> reached = query.subquery(UUID.class);
                var meter = reached.from(Meter.class);
                reached.select(meter.get("id")).where(
                        cb.equal(meter.get("id"), root.get("meterId")),
                        cb.greaterThanOrEqualTo(meter.get("currentValue"), root.get("nextDueMeterValue")));
                Predicate overdue = cb.or(cb.lessThan(root.get("nextDueDate"), today), cb.exists(reached));
                Predicate onTime = cb.and(
                        cb.or(cb.isNull(root.get("nextDueDate")), cb.greaterThanOrEqualTo(root.get("nextDueDate"), today)),
                        cb.not(cb.exists(reached)));
                predicates.add(f.overdue() ? overdue : onTime);
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private PreventivePlan find(UUID id) {
        return planRepository.findById(id).orElseThrow(() -> ApiException.notFound("PreventivePlan", id));
    }

    static ApiException invalid(String field, String message, String constraint) {
        return new ApiException(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_FAILED, message,
                Map.of("errors", List.of(Map.of("field", field, "message", message, "constraint", constraint))));
    }

    private static Map<String, Object> auditMap(PreventivePlan plan) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", plan.getName());
        map.put("equipmentId", plan.getEquipmentId());
        map.put("triggerType", plan.getTriggerType());
        map.put("active", plan.isActive());
        return map;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
