package ma.emsi.tbiblmakina.intervention.order;

import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CANCELLED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CLOSED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.DONE;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.IN_PROGRESS;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.NEW;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.PLANNED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.WAITING_PARTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Actor;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Right;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** EF-14, ADR 0009 : les 49 couples (from, to), les droits exigés et le rang « plus avancé ». */
class WorkOrderStateMachineTest {

    private static final Actor EVERYTHING = new Actor(true, true, true);
    private static final Actor MANAGER = new Actor(true, true, true);          // UPDATE_ALL + VALIDATE
    private static final Actor ASSIGNED_TECHNICIAN = new Actor(false, true, false);
    private static final Actor OTHER_TECHNICIAN = new Actor(false, false, false);

    /** La table attendue, recopiée de l'ADR 0009 : (from, to) -> (droit, commentaire obligatoire). */
    private static final Map<String, Object[]> EXPECTED = Map.of(
            "NEW>PLANNED", new Object[] {Right.MANAGE, false},
            "NEW>CANCELLED", new Object[] {Right.MANAGE, true},
            "PLANNED>CANCELLED", new Object[] {Right.MANAGE, true},
            "PLANNED>IN_PROGRESS", new Object[] {Right.EXECUTE, false},
            "IN_PROGRESS>WAITING_PARTS", new Object[] {Right.EXECUTE, false},
            "WAITING_PARTS>IN_PROGRESS", new Object[] {Right.EXECUTE, false},
            "IN_PROGRESS>DONE", new Object[] {Right.EXECUTE, false},
            "DONE>CLOSED", new Object[] {Right.VALIDATE, false},
            "DONE>IN_PROGRESS", new Object[] {Right.VALIDATE, true});

    static Stream<Arguments> allPairs() {
        List<Arguments> pairs = new ArrayList<>();
        for (WorkOrderStatus from : WorkOrderStatus.values()) {
            for (WorkOrderStatus to : WorkOrderStatus.values()) {
                pairs.add(Arguments.of(from, to));
            }
        }
        return pairs.stream();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("allPairs")
    void everyPairIsEitherAllowedWithItsRightOrRejectedWithInvalidTransition(WorkOrderStatus from, WorkOrderStatus to) {
        Object[] expected = EXPECTED.get(from + ">" + to);
        if (expected == null) {
            assertThat(WorkOrderStateMachine.exists(from, to)).isFalse();
            assertThatThrownBy(() -> WorkOrderStateMachine.check(from, to, EVERYTHING, "commentaire"))
                    .isInstanceOf(ApiException.class)
                    .satisfies(e -> {
                        ApiException api = (ApiException) e;
                        assertThat(api.getCode()).isEqualTo("INVALID_TRANSITION");
                        assertThat(api.getStatus().value()).isEqualTo(409);
                        assertThat(api.getProperties()).containsEntry("from", from).containsEntry("to", to);
                    });
        } else {
            var transition = WorkOrderStateMachine.find(from, to).orElseThrow();
            assertThat(transition.right()).isEqualTo(expected[0]);
            assertThat(transition.commentRequired()).isEqualTo(expected[1]);
            assertThatCode(() -> WorkOrderStateMachine.check(from, to, EVERYTHING, "commentaire"))
                    .doesNotThrowAnyException();
        }
    }

    @Test
    void exactlyNineTransitionsAreDefined() {
        assertThat(WorkOrderStateMachine.all()).hasSize(EXPECTED.size());
    }

    @Test
    void cancellationIsOnlyPossibleBeforeExecution() {
        for (WorkOrderStatus from : WorkOrderStatus.values()) {
            boolean allowed = WorkOrderStateMachine.exists(from, CANCELLED);
            assertThat(allowed).as(from + " -> CANCELLED").isEqualTo(from == NEW || from == PLANNED);
        }
    }

    @Test
    void assignedTechnicianExecutesButCannotPlanCancelCloseOrReopen() {
        assertThat(WorkOrderStateMachine.allowedTargets(NEW, ASSIGNED_TECHNICIAN)).isEmpty();
        assertThat(WorkOrderStateMachine.allowedTargets(PLANNED, ASSIGNED_TECHNICIAN)).containsExactly(IN_PROGRESS);
        assertThat(WorkOrderStateMachine.allowedTargets(IN_PROGRESS, ASSIGNED_TECHNICIAN))
                .containsExactlyInAnyOrder(WAITING_PARTS, DONE);
        assertThat(WorkOrderStateMachine.allowedTargets(WAITING_PARTS, ASSIGNED_TECHNICIAN)).containsExactly(IN_PROGRESS);
        assertThat(WorkOrderStateMachine.allowedTargets(DONE, ASSIGNED_TECHNICIAN)).isEmpty();

        assertThatThrownBy(() -> WorkOrderStateMachine.check(DONE, CLOSED, ASSIGNED_TECHNICIAN, null))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "ACCESS_DENIED");
        assertThatThrownBy(() -> WorkOrderStateMachine.check(DONE, IN_PROGRESS, ASSIGNED_TECHNICIAN, "re"))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "ACCESS_DENIED");
        assertThatThrownBy(() -> WorkOrderStateMachine.check(PLANNED, CANCELLED, ASSIGNED_TECHNICIAN, "x"))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "ACCESS_DENIED");
    }

    @Test
    void unassignedTechnicianCanDoNothing() {
        for (WorkOrderStatus from : WorkOrderStatus.values()) {
            assertThat(WorkOrderStateMachine.allowedTargets(from, OTHER_TECHNICIAN)).isEmpty();
        }
    }

    @Test
    void managerSeesEveryDefinedTarget() {
        for (WorkOrderStatus from : WorkOrderStatus.values()) {
            assertThat(WorkOrderStateMachine.allowedTargets(from, MANAGER)).isEqualTo(WorkOrderStateMachine.targets(from));
        }
    }

    @Test
    void reopeningRequiresValidateRightAndAComment() {
        Actor validatorOnly = new Actor(false, false, true);
        assertThat(WorkOrderStateMachine.allowedTargets(DONE, validatorOnly)).containsExactlyInAnyOrder(CLOSED, IN_PROGRESS);
        assertThatThrownBy(() -> WorkOrderStateMachine.check(DONE, IN_PROGRESS, validatorOnly, "  "))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getProperties()).containsEntry("reason", "COMMENT_REQUIRED"));
        assertThatCode(() -> WorkOrderStateMachine.check(DONE, IN_PROGRESS, validatorOnly, "Fuite revenue"))
                .doesNotThrowAnyException();
    }

    @Test
    void cancellationRequiresAComment() {
        assertThatThrownBy(() -> WorkOrderStateMachine.check(NEW, CANCELLED, MANAGER, null))
                .isInstanceOf(ApiException.class)
                .hasFieldOrPropertyWithValue("code", "TRANSITION_PRECONDITION_FAILED");
    }

    @Test
    void terminalStatusesHaveNoOutgoingTransition() {
        assertThat(WorkOrderStateMachine.isTerminal(CLOSED)).isTrue();
        assertThat(WorkOrderStateMachine.isTerminal(CANCELLED)).isTrue();
        EnumSet.complementOf(EnumSet.of(CLOSED, CANCELLED))
                .forEach(s -> assertThat(WorkOrderStateMachine.isTerminal(s)).as(s.name()).isFalse());
    }

    @Test
    void moreAdvancedFollowsTheLifecycleAndStartedWorkBeatsCancellation() {
        assertThat(WorkOrderStateMachine.isMoreAdvanced(PLANNED, NEW)).isTrue();
        assertThat(WorkOrderStateMachine.isMoreAdvanced(IN_PROGRESS, PLANNED)).isTrue();
        assertThat(WorkOrderStateMachine.isMoreAdvanced(DONE, WAITING_PARTS)).isTrue();
        assertThat(WorkOrderStateMachine.isMoreAdvanced(CLOSED, DONE)).isTrue();
        // Annulation (avant exécution) contre démarrage : le démarrage l'emporte.
        assertThat(WorkOrderStateMachine.isMoreAdvanced(IN_PROGRESS, CANCELLED)).isTrue();
        assertThat(WorkOrderStateMachine.isMoreAdvanced(CANCELLED, PLANNED)).isTrue();
        // Cycle IN_PROGRESS / WAITING_PARTS : même rang, départagé à l'horodatage en phase 7.
        assertThat(WorkOrderStateMachine.isMoreAdvanced(WAITING_PARTS, IN_PROGRESS)).isFalse();
        assertThat(WorkOrderStateMachine.isMoreAdvanced(IN_PROGRESS, WAITING_PARTS)).isFalse();
        assertThat(WorkOrderStateMachine.isMoreAdvanced(NEW, NEW)).isFalse();
    }
}
