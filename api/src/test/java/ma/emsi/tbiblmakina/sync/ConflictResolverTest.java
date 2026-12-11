package ma.emsi.tbiblmakina.sync;

import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CANCELLED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.CLOSED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.DONE;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.IN_PROGRESS;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.PLANNED;
import static ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.WAITING_PARTS;
import static ma.emsi.tbiblmakina.sync.ConflictResolver.FieldOutcome.ALREADY_EQUAL;
import static ma.emsi.tbiblmakina.sync.ConflictResolver.FieldOutcome.APPLY;
import static ma.emsi.tbiblmakina.sync.ConflictResolver.FieldOutcome.CONFLICT;
import static ma.emsi.tbiblmakina.sync.ConflictResolver.FieldOutcome.NOT_CHANGED_BY_MOBILE;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import ma.emsi.tbiblmakina.sync.ConflictResolver.StatusOutcome;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Stratégie de conflits du cahier des charges §7.1 (ENF-41), ADR 0015. */
class ConflictResolverTest {

    @Nested
    class FieldByField {

        @Test
        void onlyTheMobileChangedTheField_itIsApplied() {
            assertThat(ConflictResolver.mergeField("ancien", "nouveau", "ancien")).isEqualTo(APPLY);
            assertThat(ConflictResolver.mergeField(null, "rapport", null)).isEqualTo(APPLY);
            assertThat(ConflictResolver.mergeField("rapport", null, "rapport")).isEqualTo(APPLY);
        }

        @Test
        void theMobileDidNotTouchTheField_theServerValueStays() {
            assertThat(ConflictResolver.mergeField("ancien", "ancien", "modifié au bureau"))
                    .isEqualTo(NOT_CHANGED_BY_MOBILE);
            assertThat(ConflictResolver.mergeField(null, null, null)).isEqualTo(NOT_CHANGED_BY_MOBILE);
        }

        @Test
        void bothSidesWroteTheSameValue_orReplay_nothingToDo() {
            assertThat(ConflictResolver.mergeField("ancien", "même", "même")).isEqualTo(ALREADY_EQUAL);
        }

        @Test
        void bothSidesChangedTheFieldDifferently_realConflict() {
            assertThat(ConflictResolver.mergeField("ancien", "mobile", "bureau")).isEqualTo(CONFLICT);
            assertThat(ConflictResolver.mergeField(null, "mobile", "bureau")).isEqualTo(CONFLICT);
        }

        @Test
        void blankStringsAndNumberScalesAreNotChanges() {
            assertThat(ConflictResolver.mergeField(" texte ", "texte", "texte")).isEqualTo(NOT_CHANGED_BY_MOBILE);
            assertThat(ConflictResolver.mergeField("", null, "bureau")).isEqualTo(NOT_CHANGED_BY_MOBILE);
            assertThat(ConflictResolver.mergeField(new BigDecimal("1.50"), new BigDecimal("1.5"), new BigDecimal("2")))
                    .isEqualTo(NOT_CHANGED_BY_MOBILE);
            assertThat(ConflictResolver.mergeField(new BigDecimal("1.5"), 2, new BigDecimal("1.500"))).isEqualTo(APPLY);
        }

        @Test
        void identifiersAndBooleansAreComparedByValue() {
            UUID cause = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            assertThat(ConflictResolver.mergeField(null, cause, null)).isEqualTo(APPLY);
            assertThat(ConflictResolver.mergeField(null, cause, other)).isEqualTo(CONFLICT);
            assertThat(ConflictResolver.mergeField(false, true, false)).isEqualTo(APPLY);
        }
    }

    @Nested
    class Status {

        @Test
        void sameStatusOnBothSides_alreadyThere() {
            assertThat(ConflictResolver.resolveStatus(DONE, DONE, false)).isEqualTo(StatusOutcome.ALREADY_THERE);
            assertThat(ConflictResolver.resolveStatus(DONE, DONE, true)).isEqualTo(StatusOutcome.ALREADY_THERE);
        }

        @Test
        void theMostAdvancedTransitionWins() {
            // Le mobile est plus avancé : sa transition s'applique.
            assertThat(ConflictResolver.resolveStatus(IN_PROGRESS, DONE, false)).isEqualTo(StatusOutcome.APPLY);
            assertThat(ConflictResolver.resolveStatus(PLANNED, IN_PROGRESS, false)).isEqualTo(StatusOutcome.APPLY);
            // Le serveur est déjà plus loin (clôturé, ou un collègue a terminé) : la transition est sans objet.
            assertThat(ConflictResolver.resolveStatus(CLOSED, DONE, false)).isEqualTo(StatusOutcome.SUPERSEDED);
            assertThat(ConflictResolver.resolveStatus(DONE, WAITING_PARTS, false)).isEqualTo(StatusOutcome.SUPERSEDED);
        }

        @Test
        void sameRankCycle_isApplied() {
            assertThat(ConflictResolver.resolveStatus(WAITING_PARTS, IN_PROGRESS, false)).isEqualTo(StatusOutcome.APPLY);
            assertThat(ConflictResolver.resolveStatus(IN_PROGRESS, WAITING_PARTS, false)).isEqualTo(StatusOutcome.APPLY);
        }

        @Test
        void cancelledAtTheOfficeWhileWorkWasDoneOffline_isAManualConflict() {
            assertThat(ConflictResolver.resolveStatus(CANCELLED, IN_PROGRESS, false))
                    .isEqualTo(StatusOutcome.CONFLICT_CANCELLED);
            assertThat(ConflictResolver.resolveStatus(CANCELLED, DONE, false)).isEqualTo(StatusOutcome.CONFLICT_CANCELLED);
        }

        @Test
        void reopenedAtTheOfficeSinceTheMobileBase_doneOnTheOldBaseIsAManualConflict() {
            // Le responsable a rouvert l'OT (DONE → IN_PROGRESS) après la base du mobile ; le technicien, hors ligne,
            // a terminé sur l'ancienne base : « la plus avancée gagne » ne s'applique pas.
            assertThat(ConflictResolver.resolveStatus(IN_PROGRESS, DONE, true)).isEqualTo(StatusOutcome.CONFLICT_ROLLBACK);
            assertThat(ConflictResolver.resolveStatus(IN_PROGRESS, CLOSED, true)).isEqualTo(StatusOutcome.CONFLICT_ROLLBACK);
        }

        @Test
        void afterARollback_aTransitionThatDoesNotGoFurtherIsStillApplied() {
            assertThat(ConflictResolver.resolveStatus(IN_PROGRESS, WAITING_PARTS, true)).isEqualTo(StatusOutcome.APPLY);
            assertThat(ConflictResolver.resolveStatus(DONE, WAITING_PARTS, true)).isEqualTo(StatusOutcome.SUPERSEDED);
        }

        @Test
        void rollbackDetection() {
            assertThat(ConflictResolver.isRollback(DONE, IN_PROGRESS)).isTrue();
            assertThat(ConflictResolver.isRollback(IN_PROGRESS, WAITING_PARTS)).isFalse();
            assertThat(ConflictResolver.isRollback(WAITING_PARTS, IN_PROGRESS)).isFalse();
            assertThat(ConflictResolver.isRollback(null, PLANNED)).isFalse();
        }
    }
}
