package ma.emsi.tbiblmakina.meta;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Precondition;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Right;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;

/**
 * Tableau des transitions d'OT et de leurs conditions, tiré de {@link WorkOrderStateMachine} (ADR 0009).
 * Le mobile le met en cache et vérifie que sa copie restreinte hors ligne en est un sous-ensemble exact
 * (ADR 0014). Une copie est versionnée dans {@code docs/contracts/work-order-transitions.json} et
 * régénérée par {@code WorkOrderTransitionsContractTest}.
 *
 * @param contractVersion incrémenté quand la forme du document change (pas son contenu)
 */
public record WorkOrderTransitionsContract(
        int contractVersion,
        List<WorkOrderStatus> statuses,
        /** Rang « plus avancé » (§7.1) : la transition la plus avancée gagne lors d'une synchronisation. */
        Map<WorkOrderStatus, Integer> ranks,
        List<RightInfo> rights,
        List<PreconditionInfo> preconditions,
        List<TransitionInfo> transitions) {

    public static final int CONTRACT_VERSION = 1;

    public record RightInfo(Right code, String grantedBy) {
    }

    public record PreconditionInfo(Precondition code, String errorCode, String reason, String description) {
    }

    public record TransitionInfo(WorkOrderStatus from, WorkOrderStatus to, Right right, boolean commentRequired,
            List<Precondition> preconditions) {
    }

    public static WorkOrderTransitionsContract current() {
        List<WorkOrderStatus> statuses = List.of(WorkOrderStatus.values());
        Map<WorkOrderStatus, Integer> ranks = new LinkedHashMap<>();
        statuses.forEach(s -> ranks.put(s, WorkOrderStateMachine.rank(s)));
        return new WorkOrderTransitionsContract(
                CONTRACT_VERSION,
                statuses,
                ranks,
                Arrays.stream(Right.values()).map(r -> new RightInfo(r, r.grantedBy())).toList(),
                Arrays.stream(Precondition.values())
                        .map(p -> new PreconditionInfo(p, p.errorCode(), p.reason(), p.description())).toList(),
                WorkOrderStateMachine.all().stream()
                        .map(t -> new TransitionInfo(t.from(), t.to(), t.right(), t.commentRequired(), t.preconditions()))
                        .toList());
    }
}
