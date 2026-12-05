package ma.emsi.tbiblmakina.intervention.order;

import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CANCELLED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CLOSED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.DONE;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.IN_PROGRESS;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.NEW;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.PLANNED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.WAITING_PARTS;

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

    /** Droit exigé par une transition. */
    public enum Right { MANAGE, EXECUTE, VALIDATE }

    /** Transition autorisée : droit exigé et commentaire obligatoire ou non. */
    public record Transition(WorkOrderStatus from, WorkOrderStatus to, Right right, boolean commentRequired) {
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
        add(NEW, PLANNED, Right.MANAGE, false);
        add(NEW, CANCELLED, Right.MANAGE, true);
        add(PLANNED, CANCELLED, Right.MANAGE, true);
        add(PLANNED, IN_PROGRESS, Right.EXECUTE, false);
        add(IN_PROGRESS, WAITING_PARTS, Right.EXECUTE, false);
        add(WAITING_PARTS, IN_PROGRESS, Right.EXECUTE, false);
        add(IN_PROGRESS, DONE, Right.EXECUTE, false);
        add(DONE, CLOSED, Right.VALIDATE, false);
        add(DONE, IN_PROGRESS, Right.VALIDATE, true); // réouverture
    }

    private WorkOrderStateMachine() {
    }

    private static void add(WorkOrderStatus from, WorkOrderStatus to, Right right, boolean commentRequired) {
        TRANSITIONS.computeIfAbsent(from, k -> new LinkedHashMap<>()).put(to, new Transition(from, to, right, commentRequired));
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
                    "A comment is required for this transition", Map.of("reason", "COMMENT_REQUIRED"));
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
