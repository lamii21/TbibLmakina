package ma.emsi.tbiblmakina.preventive;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.order.WorkOrder;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderService;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderService.PreventiveCommand;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderService.TaskTemplate;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.organization.OrganizationTime;
import ma.emsi.tbiblmakina.preventive.PlanQueries.WorkOrderRef;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Génération automatique des OT préventifs (EF-22, ADR 0010).
 *
 * <ul>
 *   <li>{@link #runAll()} : passage de la tâche planifiée, sous verrou consultatif PostgreSQL
 *       (une seule exécution à la fois, toutes instances confondues) ;</li>
 *   <li>chaque plan est traité dans sa propre transaction, sous verrou de la ligne du plan ;</li>
 *   <li>l'index uq_work_orders_open_preventive refuse de toute façon un second OT ouvert.</li>
 * </ul>
 */
@Slf4j
@Service
public class PreventiveGenerator {

    /** Clé du verrou consultatif de la tâche (« TBL_PREV »). */
    static final long LOCK_KEY = 0x54424C5F50524556L;
    /** Heure de début prévue d'un OT généré, dans le fuseau de l'usine. */
    static final LocalTime PLANNED_TIME = LocalTime.of(8, 0);

    private final PreventivePlanRepository planRepository;
    private final PlanTaskRepository taskRepository;
    private final PreventivePlanService planService;
    private final PlanQueries queries;
    private final WorkOrderService workOrderService;
    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final UserDirectory userDirectory;
    private final NotificationService notificationService;
    private final OrganizationTime organizationTime;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate outerTx;
    private final TransactionTemplate planTx;
    private final Clock clock;

    public PreventiveGenerator(PreventivePlanRepository planRepository, PlanTaskRepository taskRepository,
            PreventivePlanService planService, PlanQueries queries, WorkOrderService workOrderService,
            EquipmentRepository equipmentRepository, UserRepository userRepository, UserDirectory userDirectory,
            NotificationService notificationService, OrganizationTime organizationTime, JdbcTemplate jdbc,
            PlatformTransactionManager transactionManager, Clock clock) {
        this.planRepository = planRepository;
        this.taskRepository = taskRepository;
        this.planService = planService;
        this.queries = queries;
        this.workOrderService = workOrderService;
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.userDirectory = userDirectory;
        this.notificationService = notificationService;
        this.organizationTime = organizationTime;
        this.jdbc = jdbc;
        this.outerTx = new TransactionTemplate(transactionManager);
        this.planTx = new TransactionTemplate(transactionManager);
        this.planTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    /** Résultat pour un plan : OT créé, ou OT déjà ouvert, ou rien (plan non dû). */
    public record Outcome(boolean created, WorkOrderRef workOrder) {
        static final Outcome NOTHING = new Outcome(false, null);
    }

    /** Bilan d'un passage de la tâche ; {@code ran} est faux si une autre exécution tenait le verrou. */
    public record RunReport(boolean ran, int plans, int generated) {
    }

    /** Passage de la tâche planifiée : tous les plans actifs. */
    public RunReport runAll() {
        RunReport report = outerTx.execute(status -> {
            Boolean locked = jdbc.queryForObject("SELECT pg_try_advisory_xact_lock(?)", Boolean.class, LOCK_KEY);
            if (!Boolean.TRUE.equals(locked)) {
                return new RunReport(false, 0, 0);
            }
            List<UUID> planIds = planRepository.findByActiveTrueOrderByNameAsc().stream()
                    .map(PreventivePlan::getId).toList();
            int generated = 0;
            for (UUID planId : planIds) {
                try {
                    if (generate(planId, false).created()) {
                        generated++;
                    }
                } catch (RuntimeException e) {
                    // Un plan en erreur (données incohérentes) ne bloque pas les autres.
                    log.warn("Preventive generation failed for plan {}: {}", planId, e.toString());
                }
            }
            return new RunReport(true, planIds.size(), generated);
        });
        if (report != null && report.generated() > 0) {
            log.info("Preventive generation: {} work order(s) generated from {} active plan(s)", report.generated(),
                    report.plans());
        }
        return report;
    }

    /** « Générer maintenant » : crée l'OT même si l'échéance n'est pas atteinte, jamais un second OT ouvert. */
    public Outcome generateNow(UUID planId) {
        return generate(planId, true);
    }

    /** Génère l'OT du plan s'il est dû (ou si {@code force}), dans une nouvelle transaction. */
    Outcome generate(UUID planId, boolean force) {
        try {
            return planTx.execute(status -> generateLocked(planId, force));
        } catch (DataIntegrityViolationException e) {
            // Index uq_work_orders_open_preventive : un OT ouvert existe déjà pour ce plan.
            Optional<WorkOrderRef> open = queries.openWorkOrder(planId);
            if (open.isEmpty()) {
                throw e; // autre contrainte : vraie erreur
            }
            log.debug("Plan {} already has an open work order: {}", planId, e.getMostSpecificCause().getMessage());
            return new Outcome(false, open.get());
        }
    }

    private Outcome generateLocked(UUID planId, boolean force) {
        PreventivePlan plan = planRepository.findByIdForUpdate(planId).orElse(null);
        if (plan == null) {
            if (force) {
                throw ApiException.notFound("PreventivePlan", planId);
            }
            return Outcome.NOTHING;
        }
        PreventiveSchedule.Result schedule = planService.refreshSchedule(plan);
        Optional<WorkOrderRef> open = queries.openWorkOrder(planId);
        if (open.isPresent()) {
            return new Outcome(false, open.get());
        }
        if (!force && (!plan.isActive() || !schedule.due())) {
            return Outcome.NOTHING;
        }

        WorkOrder workOrder = workOrderService.createPreventive(command(plan, schedule));
        plan.setLastGeneratedAt(clock.instant());
        if (workOrder.getStatus() == ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.NEW) {
            // Pas de technicien par défaut : les responsables du site planifient l'OT.
            UUID siteId = equipmentRepository.findWithDetailsById(plan.getEquipmentId())
                    .map(e -> e.getArea().getSite().getId()).orElse(null);
            if (siteId != null) {
                notificationService.notify(userDirectory.managersOfSite(siteId),
                        NotificationType.PREVENTIVE_WORK_ORDER_GENERATED, "WorkOrder", workOrder.getId(),
                        WorkOrderService.payload(workOrder));
            }
        }
        planRepository.flush();
        return new Outcome(true, queries.openWorkOrder(planId).orElse(null));
    }

    private PreventiveCommand command(PreventivePlan plan, PreventiveSchedule.Result schedule) {
        ZoneId zone = organizationTime.zone();
        LocalDate today = organizationTime.today();
        Instant now = clock.instant();
        LocalDate target = schedule.effectiveDueDate() == null || schedule.effectiveDueDate().isBefore(today)
                ? today : schedule.effectiveDueDate();
        Instant plannedStart = target.atTime(PLANNED_TIME).atZone(zone).toInstant();
        if (plannedStart.isBefore(now)) {
            plannedStart = now;
        }
        // Fin de la journée d'échéance (minuit suivant, heure de l'usine).
        Instant dueAt = target.plusDays(1).atStartOfDay(zone).toInstant();
        List<TaskTemplate> tasks = taskRepository.findByPlanIdOrderByPositionAsc(plan.getId()).stream()
                .map(t -> new TaskTemplate(t.getId(), t.getPosition(), t.getTaskType(), t.getLabel(), t.getUnit(),
                        t.getMinValue(), t.getMaxValue()))
                .toList();
        return new PreventiveCommand(plan.getId(), plan.getEquipmentId(), plan.getDefaultPriority(), plan.getName(),
                plan.getDescription(), plannedStart, dueAt, plan.getEstimatedMinutes(), plan.getRequiredSkills(),
                activeTechnician(plan.getDefaultTechnicianId()), tasks);
    }

    /** Le technicien par défaut, s'il est toujours actif ; sinon l'OT reste à planifier. */
    private UUID activeTechnician(UUID id) {
        if (id == null) {
            return null;
        }
        return userRepository.findById(id).filter(u -> u.isActive() && u.hasRole(RoleCode.TECHNICIAN))
                .map(u -> id).orElse(null);
    }
}
