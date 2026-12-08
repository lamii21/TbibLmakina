package ma.emsi.tbiblmakina.intervention.order;

import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CANCELLED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CLOSED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.DONE;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.IN_PROGRESS;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.NEW;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.PLANNED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.WAITING_PARTS;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import org.springframework.http.HttpStatus;

/**
 * Machine à états des OT (EF-14, ADR 0009). Classe pure, sans dépendance à Spring ni à la base :
 * le service des OT l'utilise pour chaque changement de statut, et la synchronisation mobile
 * (phase 7) l'utilisera pour résoudre les conflits (« la transition la plus avancée gagne »).
 *
 * <pre>
 * NEW ──► PLANNED ──► IN_PROGRESS ⇄ WAITING_PARTS
 *  │         │            │  ▲
 *  └──► CANCELLED ◄───────┘  │ (réouverture, VALIDATE)
 *                         ▼  │
 *                         DONE ──► CLOSED
 * </pre>
 *
 * <p>Chaque transition exige un droit :
 * <ul>
 *   <li>{@link Right#MANAGE} : WORK_ORDER_UPDATE_ALL (responsable) ;</li>
 *   <li>{@link Right#EXECUTE} : WORK_ORDER_UPDATE_ALL, ou WORK_ORDER_UPDATE_ASSIGNED sur un OT affecté ;</li>
 *   <li>{@link Right#VALIDATE} : WORK_ORDER_VALIDATE (clôture, réouverture).</li>
 * </ul>
 * Les conditions métier (technicien affecté, consignation, rapport…) sont vérifiées par le service.
 */
public final class WorkOrderStateMachine {

    /** Droit exigé par une transition, et les permissions qui le donnent (voir {@code WorkOrderAccess}). */
    public enum Right {
        MANAGE("WORK_ORDER_UPDATE_ALL"),
        EXECUTE("WORK_ORDER_UPDATE_ALL, or WORK_ORDER_UPDATE_ASSIGNED on a work order assigned to the user"),
        VALIDATE("WORK_ORDER_VALIDATE");

        private final String grantedBy;

        Right(String grantedBy) {
            this.grantedBy = grantedBy;
        }

        public String grantedBy() {
            return grantedBy;
        }
    }

    /**
     * Condition métier d'une transition, vérifiée par {@code WorkOrderService} (ADR 0009, ADR 0010). Le nom
     * est le {@code reason} de la 422 {@code TRANSITION_PRECONDITION_FAILED}, sauf {@link #LOCKOUT_REQUIRED}
     * qui a son propre code d'erreur. Le tableau est publié par {@code GET /api/meta/work-order-transitions}
     * pour le mobile hors ligne (ADR 0014).
     */
    public enum Precondition {
        COMMENT_REQUIRED("A non-blank comment is given"),
        ASSIGNEE_REQUIRED("At least one technician is assigned"),
        PLANNED_START_REQUIRED("A planned start is set"),
        LOCKOUT_REQUIRED("Equipment of criticality A: every lockout step is checked, a LOTO_PROOF photo is "
                + "attached and the lockout is completed", ErrorCodes.LOCKOUT_REQUIRED),
        REPORT_INCOMPLETE("The action report is filled; a CORRECTIVE work order also has cause and remedy codes"),
        TASKS_INCOMPLETE("Every routine step is done"),
        LABOR_RUNNING("No timer is running"),
        LABOR_REQUIRED("At least one finished time entry is recorded"),
        RESTART_TIME_REQUIRED("If a downtime is open, machineRestartedAt is given, between the downtime start "
                + "and now (5 min tolerance)"),
        PREVENTIVE_SUPERSEDED("Preventive work order: no newer open work order of the same plan");

        private final String description;
        private final String errorCode;

        Precondition(String description) {
            this(description, ErrorCodes.TRANSITION_PRECONDITION_FAILED);
        }

        Precondition(String description, String errorCode) {
            this.description = description;
            this.errorCode = errorCode;
        }

        public String description() {
            return description;
        }

        /** Code de l'erreur 422 renvoyée si la condition n'est pas remplie. */
        public String errorCode() {
            return errorCode;
        }

        /** {@code reason} de l'erreur, ou null quand l'erreur a son propre code. */
        public String reason() {
            return ErrorCodes.TRANSITION_PRECONDITION_FAILED.equals(errorCode) ? name() : null;
        }
    }

    /** Transition autorisée : droit exigé, commentaire obligatoire ou non, conditions métier. */
    public record Transition(WorkOrderStatus from, WorkOrderStatus to, Right right, boolean commentRequired,
            List<Precondition> preconditions) {
    }

    /** Droits de l'utilisateur courant sur un OT donné. */
    public record Actor(boolean canManage, boolean canExecute, boolean canValidate) {

        public boolean has(Right right) {
            return switch (right) {
                case MANAGE -> canManage;
                case EXECUTE -> canExecute;
                case VALIDATE -> canValidate;
            };
        }
    }

    private static final Map<WorkOrderStatus, Map<WorkOrderStatus, Transition>> TRANSITIONS =
            new EnumMap<>(WorkOrderStatus.class);

    /**
     * Rang utilisé par {@link #isMoreAdvanced}. CANCELLED se place après PLANNED et avant
     * IN_PROGRESS : une annulation n'est possible qu'avant l'exécution, donc si l'un des deux côtés
     * a démarré le travail, le démarrage l'emporte. IN_PROGRESS et WAITING_PARTS ont le même rang
     * (cycle) : la phase 7 les départage à l'horodatage.
     */
    private static final Map<WorkOrderStatus, Integer> RANK = new EnumMap<>(Map.of(
            NEW, 0, PLANNED, 1, CANCELLED, 2, IN_PROGRESS, 3, WAITING_PARTS, 3, DONE, 4, CLOSED, 5));

    static {
        add(NEW, PLANNED, Right.MANAGE, false, Precondition.ASSIGNEE_REQUIRED, Precondition.PLANNED_START_REQUIRED);
        add(NEW, CANCELLED, Right.MANAGE, true);
        add(PLANNED, CANCELLED, Right.MANAGE, true);
        add(PLANNED, IN_PROGRESS, Right.EXECUTE, false, Precondition.LOCKOUT_REQUIRED);
        add(IN_PROGRESS, WAITING_PARTS, Right.EXECUTE, false);
        add(WAITING_PARTS, IN_PROGRESS, Right.EXECUTE, false);
        add(IN_PROGRESS, DONE, Right.EXECUTE, false, Precondition.REPORT_INCOMPLETE, Precondition.TASKS_INCOMPLETE,
                Precondition.LABOR_RUNNING, Precondition.LABOR_REQUIRED, Precondition.RESTART_TIME_REQUIRED);
        add(DONE, CLOSED, Right.VALIDATE, false);
        add(DONE, IN_PROGRESS, Right.VALIDATE, true, Precondition.PREVENTIVE_SUPERSEDED); // réouverture
    }

    private WorkOrderStateMachine() {
    }

    private static void add(WorkOrderStatus from, WorkOrderStatus to, Right right, boolean commentRequired,
            Precondition... preconditions) {
        List<Precondition> all = new ArrayList<>();
        if (commentRequired) {
            all.add(Precondition.COMMENT_REQUIRED);
        }
        all.addAll(List.of(preconditions));
        TRANSITIONS.computeIfAbsent(from, k -> new LinkedHashMap<>())
                .put(to, new Transition(from, to, right, commentRequired, List.copyOf(all)));
    }

    /** Toutes les transitions définies (documentation, tests). */
    public static List<Transition> all() {
        return TRANSITIONS.values().stream().flatMap(m -> m.values().stream()).toList();
    }

    public static Optional<Transition> find(WorkOrderStatus from, WorkOrderStatus to) {
        return Optional.ofNullable(TRANSITIONS.getOrDefault(from, Map.of()).get(to));
    }

    public static boolean exists(WorkOrderStatus from, WorkOrderStatus to) {
        return find(from, to).isPresent();
    }

    /** Statuts atteignables depuis {@code from}, quel que soit l'acteur. */
    public static Set<WorkOrderStatus> targets(WorkOrderStatus from) {
        Map<WorkOrderStatus, Transition> out = TRANSITIONS.get(from);
        return out == null ? Collections.emptySet() : Collections.unmodifiableSet(EnumSet.copyOf(out.keySet()));
    }

    /** Statuts que cet acteur peut atteindre depuis {@code from} (colonnes autorisées du Kanban). */
    public static Set<WorkOrderStatus> allowedTargets(WorkOrderStatus from, Actor actor) {
        Set<WorkOrderStatus> result = EnumSet.noneOf(WorkOrderStatus.class);
        TRANSITIONS.getOrDefault(from, Map.of()).values().stream()
                .filter(t -> actor.has(t.right()))
                .forEach(t -> result.add(t.to()));
        return result;
    }

    /**
     * Vérifie qu'une transition existe et que l'acteur a le droit de la faire.
     *
     * @throws ApiException 409 {@code INVALID_TRANSITION} si la transition n'existe pas,
     *                      403 {@code ACCESS_DENIED} si l'acteur n'a pas le droit exigé,
     *                      422 {@code TRANSITION_PRECONDITION_FAILED} si le commentaire obligatoire manque
     */
    public static Transition check(WorkOrderStatus from, WorkOrderStatus to, Actor actor, String comment) {
        Transition transition = find(from, to).orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                ErrorCodes.INVALID_TRANSITION, "Transition " + from + " -> " + to + " is not allowed",
                Map.of("from", from, "to", to, "allowed", allowedTargets(from, actor))));
        if (!actor.has(transition.right())) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCodes.ACCESS_DENIED,
                    "You do not have permission to perform this transition",
                    Map.of("from", from, "to", to, "requiredRight", transition.right()));
        }
        if (transition.commentRequired() && (comment == null || comment.isBlank())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.TRANSITION_PRECONDITION_FAILED,
                    "A comment is required for this transition", Map.of("reason", Precondition.COMMENT_REQUIRED.name()));
        }
        return transition;
    }

    public static int rank(WorkOrderStatus status) {
        return RANK.get(status);
    }

    /** Vrai si {@code a} est strictement plus avancé que {@code b} dans le cycle de vie. */
    public static boolean isMoreAdvanced(WorkOrderStatus a, WorkOrderStatus b) {
        return rank(a) > rank(b);
    }

    /** Statut final : aucune transition sortante (CLOSED, CANCELLED). */
    public static boolean isTerminal(WorkOrderStatus status) {
        return targets(status).isEmpty();
    }
}
