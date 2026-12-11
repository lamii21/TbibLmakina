package ma.emsi.tbiblmakina.intervention.order;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.AttachmentKind;
import ma.emsi.tbiblmakina.attachment.AttachmentRepository;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.intervention.EquipmentStatusUpdater;
import ma.emsi.tbiblmakina.intervention.InterventionNumbers;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.StatusChangeResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.TransitionRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderCreateRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderDetail;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderSummary;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderUpdateRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Actor;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Precondition;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Transition;
import ma.emsi.tbiblmakina.lockout.LockoutChecklistItem;
import ma.emsi.tbiblmakina.lockout.LockoutChecklistService;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.Permission;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.sync.ConflictKind;
import ma.emsi.tbiblmakina.sync.ConflictResolver;
import ma.emsi.tbiblmakina.sync.ConflictResolver.StatusOutcome;
import ma.emsi.tbiblmakina.sync.SyncConflictRecorder;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ordres de travail : création, lecture filtrée (« les siens »), mise à jour, affectation et
 * changements de statut (EF-12 à EF-16, EI-07). Règles de temps d'arrêt et d'état de
 * l'équipement : ADR 0009.
 */
@Service
@RequiredArgsConstructor
public class WorkOrderService {

    static final Set<String> SORTABLE = Set.of("number", "createdAt", "updatedAt", "plannedStart", "dueAt",
            "priority", "status", "title");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "createdAt");
    /** Tolérance d'horloge entre un téléphone et le serveur pour un horodatage « maintenant ». */
    public static final Duration CLOCK_SKEW = Duration.ofMinutes(5);

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderAssignmentRepository assignmentRepository;
    private final WorkOrderStatusChangeRepository historyRepository;
    private final WorkOrderLaborRepository laborRepository;
    private final WorkOrderLockoutStepRepository lockoutStepRepository;
    private final AttachmentRepository attachmentRepository;
    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final LockoutChecklistService lockoutChecklistService;
    private final EquipmentStatusUpdater equipmentStatus;
    private final InterventionNumbers numbers;
    private final NotificationService notificationService;
    private final WorkOrderAccess access;
    private final WorkOrderMapper mapper;
    private final AuditService auditService;
    private final WorkOrderTaskRepository taskRepository;
    private final ApplicationEventPublisher events;
    private final SyncConflictRecorder conflicts;
    private final Clock clock;

    /** Paramètres de création communs à l'OT direct et à la transformation d'une DI. */
    public record CreateCommand(
            UUID clientId,
            UUID equipmentId,
            WorkOrderType type,
            Priority priority,
            String title,
            String description,
            Instant plannedStart,
            Instant dueAt,
            Integer estimatedMinutes,
            List<String> requiredSkills,
            Set<UUID> technicianIds,
            UUID leadTechnicianId,
            Instant downtimeStart,
            UUID workRequestId,
            UUID symptomCodeId) {
    }

    /** Étape de gamme à copier dans l'OT préventif (EF-23). */
    public record TaskTemplate(UUID planTaskId, int position, TaskType type, String label, String unit,
            BigDecimal minValue, BigDecimal maxValue) {
    }

    /**
     * Paramètres d'un OT préventif généré par un plan (EF-22, ADR 0010).
     *
     * @param technicianId technicien par défaut du plan (actif, déjà vérifié) ; nul = OT NEW à planifier
     */
    public record PreventiveCommand(
            UUID planId,
            UUID equipmentId,
            Priority priority,
            String title,
            String description,
            Instant plannedStart,
            Instant dueAt,
            Integer estimatedMinutes,
            List<String> requiredSkills,
            UUID technicianId,
            List<TaskTemplate> tasks) {
    }

    // ---- Lecture ----

    @Transactional(readOnly = true)
    public PageResponse<WorkOrderSummary> search(WorkOrderSpecifications.Filter filter, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        UUID onlyMine = CurrentUser.has(Permission.WORK_ORDER_READ_ALL) ? null : CurrentUser.requireId();
        Page<WorkOrder> result = workOrderRepository.findAll(WorkOrderSpecifications.matches(filter, onlyMine), page);
        List<WorkOrderSummary> content = mapper.summaries(result.getContent());
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), PageResponse.from(result, x -> x).sort());
    }

    @Transactional(readOnly = true)
    public WorkOrderDetail get(UUID id) {
        return mapper.detail(access.readable(id));
    }

    @Transactional(readOnly = true)
    public List<StatusChangeResponse> statusHistory(UUID id) {
        return mapper.detail(access.readable(id)).statusHistory();
    }

    // ---- Création ----

    @Transactional
    public WorkOrderDetail create(WorkOrderCreateRequest r) {
        if (r.id() != null) {
            var existing = workOrderRepository.findById(r.id());
            if (existing.isPresent()) {
                // Création idempotente (id client) : on renvoie l'OT déjà créé.
                return mapper.detail(access.readable(r.id()));
            }
        }
        WorkOrder created = create(new CreateCommand(r.id(), r.equipmentId(), r.type(), r.priority(), r.title(),
                r.description(), r.plannedStart(), r.dueAt(), r.estimatedMinutes(), r.requiredSkills(),
                r.technicianIds(), r.leadTechnicianId(), r.downtimeStart(), null, null));
        return mapper.detail(created);
    }

    /** Crée un OT ; appelé aussi par la transformation d'une DI (même transaction). */
    @Transactional
    public WorkOrder create(CreateCommand c) {
        if (c.type() == WorkOrderType.PREVENTIVE) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                    "PREVENTIVE work orders are generated by preventive plans");
        }
        Instant now = clock.instant();
        Equipment equipment = equipmentRepository.findWithDetailsById(c.equipmentId())
                .orElseThrow(() -> ApiException.notFound("Equipment", c.equipmentId()));
        if (c.downtimeStart() != null && c.downtimeStart().isAfter(now.plus(CLOCK_SKEW))) {
            throw invalidTime("downtimeStart is in the future");
        }
        UUID me = CurrentUser.requireId();
        WorkOrder wo = new WorkOrder(numbers.nextWorkOrderNumber(), equipment, c.type(), c.title().trim(), me,
                c.workRequestId());
        if (c.clientId() != null) {
            wo.assignId(c.clientId());
        }
        wo.setPriority(c.priority() == null ? Priority.MEDIUM : c.priority());
        wo.setDescription(blankToNull(c.description()));
        wo.setPlannedStart(c.plannedStart());
        wo.setDueAt(c.dueAt());
        wo.setEstimatedMinutes(c.estimatedMinutes());
        wo.setRequiredSkills(c.requiredSkills() == null ? new ArrayList<>() : new ArrayList<>(c.requiredSkills()));
        wo.setDowntimeStart(c.downtimeStart());
        wo.setSymptomCodeId(c.symptomCodeId());
        workOrderRepository.saveAndFlush(wo);
        record(wo, null, WorkOrderStatus.NEW, me, now, null);

        // EI-07 : consignation obligatoire sur un équipement critique (A).
        ensureLockout(wo);
        if (c.downtimeStart() != null) {
            equipmentStatus.markDown(equipment.getId());
        }
        Set<UUID> technicians = c.technicianIds() == null ? Set.of() : c.technicianIds();
        replaceAssignments(wo, technicians, c.leadTechnicianId());
        auditService.record("WorkOrder", wo.getId(), AuditAction.CREATE, auditMap("number", wo.getNumber(),
                "equipmentId", equipment.getId(), "workRequestId", c.workRequestId()));

        // Techniciens et date prévue fournis : l'OT est planifié d'emblée.
        if (!technicians.isEmpty() && wo.getPlannedStart() != null) {
            apply(wo, WorkOrderStatus.PLANNED, null, me, now);
        }
        workOrderRepository.flush();
        return wo;
    }

    /**
     * Crée un OT préventif au nom du système (created_by et changed_by nuls, ADR 0010) : type
     * PREVENTIVE, sans DI ni temps d'arrêt, gamme copiée, consignation si criticité A. Avec un
     * technicien, l'OT est créé PLANNED. L'unicité de l'OT ouvert par plan est garantie par
     * l'appelant (verrou du plan) et par l'index uq_work_orders_open_preventive.
     */
    @Transactional
    public WorkOrder createPreventive(PreventiveCommand c) {
        Instant now = clock.instant();
        Equipment equipment = equipmentRepository.findWithDetailsById(c.equipmentId())
                .orElseThrow(() -> ApiException.notFound("Equipment", c.equipmentId()));
        WorkOrder wo = WorkOrder.preventive(numbers.nextWorkOrderNumber(), equipment, c.title().trim(), c.planId());
        wo.setPriority(c.priority() == null ? Priority.MEDIUM : c.priority());
        wo.setDescription(blankToNull(c.description()));
        wo.setPlannedStart(c.plannedStart());
        wo.setDueAt(c.dueAt());
        wo.setEstimatedMinutes(c.estimatedMinutes());
        wo.setRequiredSkills(c.requiredSkills() == null ? new ArrayList<>() : new ArrayList<>(c.requiredSkills()));
        workOrderRepository.saveAndFlush(wo);
        record(wo, null, WorkOrderStatus.NEW, null, now, null);
        for (TaskTemplate t : c.tasks()) {
            taskRepository.save(new WorkOrderTask(wo.getId(), t.planTaskId(), t.position(), t.label(), t.type(),
                    t.unit(), t.minValue(), t.maxValue()));
        }
        ensureLockout(wo);
        if (c.technicianId() != null) {
            replaceAssignments(wo, Set.of(c.technicianId()), c.technicianId());
        }
        auditService.record("WorkOrder", wo.getId(), AuditAction.CREATE, auditMap("number", wo.getNumber(),
                "equipmentId", equipment.getId(), "preventivePlanId", c.planId()));
        if (c.technicianId() != null && wo.getPlannedStart() != null) {
            apply(wo, WorkOrderStatus.PLANNED, null, null, now);
        }
        workOrderRepository.flush();
        return wo;
    }

    // ---- Mise à jour ----

    @Transactional
    public WorkOrderDetail update(UUID id, WorkOrderUpdateRequest r) {
        WorkOrder wo = access.readable(id);
        requireManage(wo);
        ApiException.checkVersion(r.version(), wo.getVersion());
        requireEditable(wo);
        if (r.type() != wo.getType() && (r.type() == WorkOrderType.PREVENTIVE || wo.getType() == WorkOrderType.PREVENTIVE)) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "The PREVENTIVE type cannot be set or removed");
        }
        wo.setType(r.type());
        wo.setPriority(r.priority());
        wo.setTitle(r.title().trim());
        wo.setDescription(blankToNull(r.description()));
        wo.setPlannedStart(r.plannedStart());
        wo.setDueAt(r.dueAt());
        wo.setEstimatedMinutes(r.estimatedMinutes());
        wo.setRequiredSkills(r.requiredSkills() == null ? new ArrayList<>() : new ArrayList<>(r.requiredSkills()));
        if (r.externalCost() != null) {
            wo.setExternalCost(r.externalCost());
        }
        auditService.record("WorkOrder", id, AuditAction.UPDATE, Map.of("title", wo.getTitle()));
        workOrderRepository.flush();
        return mapper.detail(wo);
    }

    /**
     * Remplace les techniciens affectés (EF-13). Les nouveaux sont notifiés ; les retirés sont
     * supprimés logiquement. Le technicien responsable est {@code leadId}, sinon le premier.
     */
    void replaceAssignments(WorkOrder wo, Set<UUID> technicianIds, UUID leadId) {
        if (leadId != null && !technicianIds.contains(leadId)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.INVALID_ASSIGNEE,
                    "The lead technician must be one of the assigned technicians");
        }
        List<User> technicians = userRepository.findAllById(technicianIds);
        for (UUID techId : technicianIds) {
            User user = technicians.stream().filter(u -> u.getId().equals(techId)).findFirst().orElse(null);
            if (user == null || !user.isActive() || !user.hasRole(RoleCode.TECHNICIAN)) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.INVALID_ASSIGNEE,
                        "Not an active technician: " + techId, Map.of("technicianId", techId));
            }
        }
        Instant now = clock.instant();
        List<WorkOrderAssignment> current = assignmentRepository.findByWorkOrderId(wo.getId());
        Set<UUID> kept = new HashSet<>();
        for (WorkOrderAssignment a : current) {
            if (technicianIds.contains(a.getTechnicianId())) {
                kept.add(a.getTechnicianId());
            } else {
                a.markDeleted(now);
            }
        }
        assignmentRepository.flush(); // l'index unique partiel doit voir les retraits avant les ajouts
        UUID effectiveLead = leadId != null ? leadId : technicianIds.stream().sorted().findFirst().orElse(null);
        List<UUID> added = new ArrayList<>();
        for (UUID techId : technicianIds) {
            if (!kept.contains(techId)) {
                assignmentRepository.save(new WorkOrderAssignment(wo.getId(), techId, false));
                added.add(techId);
            }
        }
        assignmentRepository.flush();
        for (WorkOrderAssignment a : assignmentRepository.findByWorkOrderId(wo.getId())) {
            boolean lead = a.getTechnicianId().equals(effectiveLead);
            if (a.isLead() != lead) {
                a.setLead(lead);
            }
        }
        if (!added.isEmpty()) {
            notificationService.notify(added, NotificationType.WORK_ORDER_ASSIGNED, "WorkOrder", wo.getId(),
                    payload(wo));
        }
    }

    List<WorkOrderAssignment> assignmentsOf(WorkOrder wo) {
        return assignmentRepository.findByWorkOrderId(wo.getId());
    }

    // ---- Statuts ----

    /** Changement de statut via la machine à états, avec les règles métier de chaque transition. */
    @Transactional
    public WorkOrderDetail transition(UUID id, TransitionRequest r) {
        WorkOrder wo = access.readable(id);
        Actor actor = access.actor(wo);
        boolean sync = r.baseVersion() != null;
        if (sync) {
            // Saisie du mobile hors ligne (ADR 0015) : stratégie du §7.1 au lieu du verrouillage optimiste.
            StatusOutcome outcome = ConflictResolver.resolveStatus(wo.getStatus(), r.to(),
                    rolledBackSince(wo.getId(), r.baseVersion()));
            if (outcome != StatusOutcome.APPLY) {
                requireExecute(wo);
                switch (outcome) {
                    case SUPERSEDED -> SyncConflictRecorder.superseded();
                    case CONFLICT_ROLLBACK, CONFLICT_CANCELLED -> conflicts.record(wo, new SyncConflictRecorder.Draft(
                            null, r.operationId(),
                            outcome == StatusOutcome.CONFLICT_ROLLBACK ? ConflictKind.STATUS_ROLLBACK
                                    : ConflictKind.CANCELLED_WORK,
                            null, null, r.to(), wo.getStatus(), transitionPayload(r)));
                    default -> {
                        // ALREADY_THERE : rejeu, ou même décision prise au bureau.
                    }
                }
                return mapper.detail(wo);
            }
        }
        Transition transition = WorkOrderStateMachine.check(wo.getStatus(), r.to(), actor, r.comment());
        if (!sync) {
            ApiException.checkVersion(r.version(), wo.getVersion());
        }
        Instant now = clock.instant();
        Instant at = occurredAt(wo, r.occurredAt(), now);
        UUID me = CurrentUser.requireId();
        WorkOrderStatus from = wo.getStatus();

        applyRules(wo, from, transition.to(), r.machineRestartedAt(), Boolean.TRUE.equals(r.machineStoppedAgain()),
                me, now, at);
        wo.changeStatus(transition.to());
        record(wo, from, transition.to(), me, at, blankToNull(r.comment()));
        auditService.record("WorkOrder", id, AuditAction.STATUS_CHANGE,
                auditMap("from", from, "to", transition.to(), "comment", blankToNull(r.comment())));
        workOrderRepository.flush();
        events.publishEvent(new WorkOrderStatusChanged(wo.getId(), from, transition.to()));
        if (wo.getPreventivePlanId() != null) {
            events.publishEvent(new PreventiveWorkOrderTransitioned(wo.getId(), wo.getPreventivePlanId(), from,
                    transition.to()));
        }
        return mapper.detail(wo);
    }

    private void applyRules(WorkOrder wo, WorkOrderStatus from, WorkOrderStatus to, Instant machineRestartedAt,
            boolean machineStoppedAgain, UUID me, Instant now, Instant at) {
        switch (to) {
            case PLANNED -> requirePlannable(wo);
            case IN_PROGRESS -> {
                if (from == WorkOrderStatus.DONE) {
                    reopen(wo, machineStoppedAgain, now);
                } else if (from == WorkOrderStatus.PLANNED) {
                    start(wo, at);
                }
            }
            case DONE -> finish(wo, machineRestartedAt, now, at);
            case CLOSED -> wo.close(me, now);
            case CANCELLED -> cancel(wo, now);
            default -> {
                // WAITING_PARTS : aucune règle supplémentaire.
            }
        }
    }

    /**
     * Heure réelle d'une transition saisie hors ligne (ADR 0015) : jamais dans le futur (tolérance d'horloge),
     * jamais avant la transition précédente, sinon l'heure du serveur.
     */
    private Instant occurredAt(WorkOrder wo, Instant occurredAt, Instant now) {
        if (occurredAt == null) {
            return now;
        }
        if (occurredAt.isAfter(now.plus(CLOCK_SKEW))) {
            throw invalidTime("occurredAt must not be in the future");
        }
        Instant at = occurredAt.isAfter(now) ? now : occurredAt;
        Instant previous = historyRepository.findFirstByWorkOrderIdOrderByChangedAtDescCreatedAtDesc(wo.getId())
                .map(WorkOrderStatusChange::getChangedAt).orElse(null);
        return previous != null && at.isBefore(previous) ? previous : at;
    }

    /** Une transition qui recule a-t-elle été faite au serveur depuis la version de base du mobile ? */
    boolean rolledBackSince(UUID workOrderId, long baseVersion) {
        return historyRepository.findByWorkOrderIdAndWorkOrderVersionGreaterThanEqual(workOrderId, baseVersion)
                .stream().anyMatch(h -> ConflictResolver.isRollback(h.getFromStatus(), h.getToStatus()));
    }

    private static Map<String, Object> transitionPayload(TransitionRequest r) {
        return auditMap("to", r.to().name(), "comment", blankToNull(r.comment()),
                "machineRestartedAt", r.machineRestartedAt() == null ? null : r.machineRestartedAt().toString(),
                "occurredAt", r.occurredAt() == null ? null : r.occurredAt().toString(),
                "baseVersion", r.baseVersion());
    }

    /**
     * Décision « appliquer la saisie du mobile » sur un conflit de statut (ADR 0015), par le responsable :
     * l'OT annulé est réactivé (IN_PROGRESS, seule sortie de CANCELLED, réservée à cette décision), puis la
     * transition visée par le mobile est appliquée si elle existe depuis le statut courant, avec ses conditions.
     */
    @Transactional
    public void applyMobileStatus(WorkOrder wo, WorkOrderStatus target, Instant machineRestartedAt,
            Instant occurredAt, String comment) {
        UUID me = CurrentUser.requireId();
        Instant now = clock.instant();
        if (wo.getStatus() == WorkOrderStatus.CANCELLED) {
            WorkOrderStatus from = wo.getStatus();
            if (wo.getActualStart() == null) {
                wo.setActualStart(now);
            }
            wo.changeStatus(WorkOrderStatus.IN_PROGRESS);
            record(wo, from, WorkOrderStatus.IN_PROGRESS, me, now, comment);
            events.publishEvent(new WorkOrderStatusChanged(wo.getId(), from, WorkOrderStatus.IN_PROGRESS));
        }
        WorkOrderStatus from = wo.getStatus();
        if (from == target) {
            workOrderRepository.flush();
            return;
        }
        if (!WorkOrderStateMachine.exists(from, target)) {
            throw ApiException.conflict(ErrorCodes.CONFLICT_NOT_RESOLVABLE,
                    "Transition " + from + " -> " + target + " is not allowed: finish the work order manually");
        }
        Instant at = occurredAt(wo, occurredAt, now);
        applyRules(wo, from, target, machineRestartedAt, false, me, now, at);
        wo.changeStatus(target);
        record(wo, from, target, me, at, comment);
        auditService.record("WorkOrder", wo.getId(), AuditAction.STATUS_CHANGE,
                auditMap("from", from, "to", target, "comment", comment, "syncConflict", "TAKE_MOBILE"));
        workOrderRepository.flush();
        events.publishEvent(new WorkOrderStatusChanged(wo.getId(), from, target));
    }

    /** Transition interne sans contrôle de droit (création planifiée, planning). */
    void apply(WorkOrder wo, WorkOrderStatus to, String comment, UUID by, Instant at) {
        WorkOrderStatus from = wo.getStatus();
        if (!WorkOrderStateMachine.exists(from, to)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCodes.INVALID_TRANSITION,
                    "Transition " + from + " -> " + to + " is not allowed");
        }
        if (to == WorkOrderStatus.PLANNED) {
            requirePlannable(wo);
        }
        wo.changeStatus(to);
        record(wo, from, to, by, at, comment);
    }

    private void requirePlannable(WorkOrder wo) {
        if (assignmentRepository.findByWorkOrderId(wo.getId()).isEmpty()) {
            throw precondition(Precondition.ASSIGNEE_REQUIRED, "Assign at least one technician before planning");
        }
        if (wo.getPlannedStart() == null) {
            throw precondition(Precondition.PLANNED_START_REQUIRED, "Set the planned start before planning");
        }
    }

    /** PLANNED → IN_PROGRESS : consignation (EI-07), début d'intervention, équipement en maintenance. */
    private void start(WorkOrder wo, Instant at) {
        ensureLockout(wo);
        if (wo.isLotoRequired() && !wo.isLockoutCompleted()) {
            List<WorkOrderLockoutStep> steps = lockoutStepRepository.findByWorkOrderIdOrderByPositionAsc(wo.getId());
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("steps", steps.size());
            details.put("checkedSteps", steps.stream().filter(WorkOrderLockoutStep::isChecked).count());
            details.put("proofPhoto", attachmentRepository.existsByWorkOrderIdAndKind(wo.getId(), AttachmentKind.LOTO_PROOF));
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.LOCKOUT_REQUIRED,
                    "Lockout (LOTO) must be completed with a photo before starting work on a critical equipment",
                    details);
        }
        if (wo.getActualStart() == null) {
            wo.setActualStart(at);
        }
        if (wo.hasOpenDowntime()) {
            equipmentStatus.markUnderMaintenance(wo.getEquipment().getId());
        }
    }

    /**
     * IN_PROGRESS → DONE : rapport complet, temps saisis, heure de remise en marche (ADR 0009).
     * L'équipement repasse RUNNING dès maintenant, la clôture ne fait que valider le rapport.
     */
    private void finish(WorkOrder wo, Instant restartedAt, Instant now, Instant at) {
        if (wo.getActionReport() == null || wo.getActionReport().isBlank()) {
            throw precondition(Precondition.REPORT_INCOMPLETE, "Describe the action performed before finishing");
        }
        if (wo.getType() == WorkOrderType.CORRECTIVE && (wo.getCauseCodeId() == null || wo.getRemedyCodeId() == null)) {
            throw precondition(Precondition.REPORT_INCOMPLETE, "Cause and remedy codes are required for a corrective work order");
        }
        long incompleteTasks = taskRepository.countByWorkOrderIdAndDoneFalse(wo.getId());
        if (incompleteTasks > 0) {
            // EF-23 : toutes les étapes de la gamme (cases, valeurs, photos) avant de terminer.
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.TRANSITION_PRECONDITION_FAILED,
                    "Complete every step of the routine before finishing",
                    Map.of("reason", Precondition.TASKS_INCOMPLETE.name(), "incompleteTasks", incompleteTasks));
        }
        if (laborRepository.existsByWorkOrderIdAndFinishedAtIsNull(wo.getId())) {
            throw precondition(Precondition.LABOR_RUNNING, "Stop the running timers before finishing");
        }
        if (!laborRepository.existsByWorkOrderIdAndFinishedAtIsNotNull(wo.getId())) {
            throw precondition(Precondition.LABOR_REQUIRED, "Record the time spent before finishing");
        }
        if (wo.hasOpenDowntime()) {
            if (restartedAt == null) {
                throw precondition(Precondition.RESTART_TIME_REQUIRED, "Give the time the machine was restarted");
            }
            if (restartedAt.isBefore(wo.getDowntimeStart()) || restartedAt.isAfter(now.plus(CLOCK_SKEW))) {
                throw invalidTime("machineRestartedAt must be between the downtime start and now");
            }
            wo.setDowntimeEnd(restartedAt);
        }
        wo.setActualEnd(wo.getActualStart() != null && at.isBefore(wo.getActualStart()) ? wo.getActualStart() : at);
        equipmentStatus.restoreIfNoOpenStoppage(wo.getEquipment().getId());
    }

    /**
     * DONE → IN_PROGRESS (réouverture, WORK_ORDER_VALIDATE) : si la machine est de nouveau à
     * l'arrêt, l'arrêt est rouvert (fin effacée) et l'équipement repasse DOWN ; sinon la fin
     * d'arrêt est conservée.
     */
    private void reopen(WorkOrder wo, boolean machineStoppedAgain, Instant now) {
        if (wo.getPreventivePlanId() != null
                && workOrderRepository.existsOtherOpenPreventive(wo.getPreventivePlanId(), wo.getId())) {
            throw precondition(Precondition.PREVENTIVE_SUPERSEDED,
                    "A newer preventive work order of the same plan is already open");
        }
        wo.setActualEnd(null);
        wo.setMeterValueAtCompletion(null);
        wo.setCompletionReadingId(null);
        if (machineStoppedAgain) {
            if (wo.getDowntimeStart() == null) {
                wo.setDowntimeStart(now);
            }
            wo.setDowntimeEnd(null);
            equipmentStatus.markDown(wo.getEquipment().getId());
        }
    }

    /** Annulation avant exécution : un arrêt encore ouvert est clos à l'instant de l'annulation. */
    private void cancel(WorkOrder wo, Instant now) {
        if (wo.hasOpenDowntime()) {
            wo.setDowntimeEnd(now);
            workOrderRepository.flush();
            equipmentStatus.restoreIfNoOpenStoppage(wo.getEquipment().getId());
        }
    }

    // ---- Consignation (EI-07) ----

    /**
     * Rend la consignation obligatoire si l'équipement est de criticité A et copie la check-list
     * sur l'OT si ce n'est pas déjà fait (criticité réévaluée au démarrage).
     */
    void ensureLockout(WorkOrder wo) {
        Equipment equipment = wo.getEquipment();
        if (equipment.getCriticality() == Criticality.A && !wo.isLotoRequired()) {
            wo.setLotoRequired(true);
        }
        if (wo.isLotoRequired() && !lockoutStepRepository.existsByWorkOrderId(wo.getId())) {
            for (LockoutChecklistItem item : lockoutChecklistService.templateFor(equipment.getFamily())) {
                lockoutStepRepository.save(new WorkOrderLockoutStep(wo.getId(), item.getId(), item.getPosition(),
                        item.getLabelFr(), item.getLabelAr()));
            }
        }
    }

    // ---- Utilitaires ----

    void requireManage(WorkOrder wo) {
        if (!access.actor(wo).canManage()) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCodes.ACCESS_DENIED,
                    "You do not have permission to perform this action");
        }
    }

    void requireExecute(WorkOrder wo) {
        if (!access.actor(wo).canExecute()) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCodes.ACCESS_DENIED,
                    "You do not have permission to perform this action");
        }
    }

    static void requireEditable(WorkOrder wo) {
        if (WorkOrderStateMachine.isTerminal(wo.getStatus())) {
            throw ApiException.conflict(ErrorCodes.WORK_ORDER_NOT_EDITABLE,
                    "A " + wo.getStatus() + " work order cannot be modified");
        }
    }

    private void record(WorkOrder wo, WorkOrderStatus from, WorkOrderStatus to, UUID by, Instant at, String comment) {
        historyRepository.save(new WorkOrderStatusChange(wo.getId(), from, to, by, at, comment, wo.getVersion()));
    }

    public static Map<String, Object> payload(WorkOrder wo) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("number", wo.getNumber());
        p.put("title", wo.getTitle());
        p.put("equipmentCode", wo.getEquipment().getCode());
        p.put("equipmentName", wo.getEquipment().getName());
        p.put("priority", wo.getPriority().name());
        if (wo.getPlannedStart() != null) {
            p.put("plannedStart", wo.getPlannedStart().toString());
        }
        return p;
    }

    static ApiException precondition(Precondition precondition, String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.TRANSITION_PRECONDITION_FAILED, message,
                Map.of("reason", precondition.name()));
    }

    static ApiException invalidTime(String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.INVALID_TIME_RANGE, message);
    }

    private static Map<String, Object> auditMap(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            if (kv[i + 1] != null) {
                map.put((String) kv[i], kv[i + 1]);
            }
        }
        return map;
    }

    static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
