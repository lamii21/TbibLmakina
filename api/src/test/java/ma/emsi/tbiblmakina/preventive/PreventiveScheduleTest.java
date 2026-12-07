package ma.emsi.tbiblmakina.preventive;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.DueReason;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.LastCompletion;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.MeterState;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.Occurrence;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.Result;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.Rule;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Échéances des plans préventifs (EF-20 à EF-22, EF-24, ADR 0010). */
class PreventiveScheduleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);

    private static Rule calendar(int n, IntervalUnit unit, int lead, LocalDate start) {
        return new Rule(TriggerType.CALENDAR, n, unit, null, lead, start, null);
    }

    private static Rule meter(String interval, int lead, String startValue) {
        return new Rule(TriggerType.METER, null, null, new BigDecimal(interval), lead, TODAY.minusYears(1),
                startValue == null ? null : new BigDecimal(startValue));
    }

    private static MeterState state(String current, String rate) {
        return new MeterState(new BigDecimal(current), rate == null ? null : new BigDecimal(rate));
    }

    @Nested
    class Calendar {

        @Test
        void firstDueDateIsTheStartDatePlusTheInterval() {
            Result r = PreventiveSchedule.compute(calendar(2, IntervalUnit.WEEK, 0, TODAY.minusDays(3)),
                    LastCompletion.NONE, MeterState.NONE, TODAY);
            assertThat(r.nextDueDate()).isEqualTo(TODAY.plusDays(11));
            assertThat(r.effectiveDueDate()).isEqualTo(TODAY.plusDays(11));
            assertThat(r.due()).isFalse();
            assertThat(r.overdueDays()).isZero();
            assertThat(r.reason()).isEqualTo(DueReason.CALENDAR);
        }

        @Test
        void theLastCompletionIsTheReference() {
            Result r = PreventiveSchedule.compute(calendar(30, IntervalUnit.DAY, 0, TODAY.minusYears(1)),
                    new LastCompletion(TODAY.minusDays(10), null), MeterState.NONE, TODAY);
            assertThat(r.referenceDate()).isEqualTo(TODAY.minusDays(10));
            assertThat(r.nextDueDate()).isEqualTo(TODAY.plusDays(20));
        }

        @Test
        void aLaterStartDateOverridesAnOlderCompletion() {
            Result r = PreventiveSchedule.compute(calendar(1, IntervalUnit.MONTH, 0, TODAY.minusDays(2)),
                    new LastCompletion(TODAY.minusMonths(3), null), MeterState.NONE, TODAY);
            assertThat(r.nextDueDate()).isEqualTo(TODAY.minusDays(2).plusMonths(1));
        }

        @Test
        void monthlyIntervalKeepsTheEndOfMonth() {
            Result r = PreventiveSchedule.compute(calendar(1, IntervalUnit.MONTH, 0, LocalDate.of(2027, 1, 31)),
                    LastCompletion.NONE, MeterState.NONE, TODAY);
            assertThat(r.nextDueDate()).isEqualTo(LocalDate.of(2027, 2, 28));
        }

        @Test
        void leadTimeTriggersGenerationBeforeTheDueDate() {
            Rule rule = calendar(7, IntervalUnit.DAY, 3, TODAY.minusDays(4)); // échéance dans 3 jours
            assertThat(PreventiveSchedule.compute(rule, LastCompletion.NONE, MeterState.NONE, TODAY).due()).isTrue();
            Rule noLead = calendar(7, IntervalUnit.DAY, 2, TODAY.minusDays(4));
            assertThat(PreventiveSchedule.compute(noLead, LastCompletion.NONE, MeterState.NONE, TODAY).due()).isFalse();
        }

        @Test
        void dueOnTheDueDateAndOverdueAfter() {
            Rule rule = calendar(7, IntervalUnit.DAY, 0, TODAY.minusDays(12));
            Result r = PreventiveSchedule.compute(rule, LastCompletion.NONE, MeterState.NONE, TODAY);
            assertThat(r.due()).isTrue();
            assertThat(r.overdueDays()).isEqualTo(5);
            assertThat(r.overdue()).isTrue();

            Rule today = calendar(7, IntervalUnit.DAY, 0, TODAY.minusDays(7));
            Result onTime = PreventiveSchedule.compute(today, LastCompletion.NONE, MeterState.NONE, TODAY);
            assertThat(onTime.due()).isTrue();
            assertThat(onTime.overdue()).isFalse();
        }
    }

    @Nested
    class Meter {

        @Test
        void nextDueValueIsTheLastCompletionValuePlusTheInterval() {
            Result r = PreventiveSchedule.compute(meter("500", 0, "1000"), new LastCompletion(TODAY.minusDays(40),
                    new BigDecimal("1480")), state("1700", "10"), TODAY);
            assertThat(r.referenceMeterValue()).isEqualByComparingTo("1480");
            assertThat(r.nextDueMeterValue()).isEqualByComparingTo("1980");
            assertThat(r.projectedMeterDueDate()).isEqualTo(TODAY.plusDays(28));
            assertThat(r.nextDueDate()).isNull();
            assertThat(r.due()).isFalse();
            assertThat(r.overdueMeterUnits()).isEqualByComparingTo("0");
        }

        @Test
        void withoutCompletionTheStartValueIsTheReference() {
            Result r = PreventiveSchedule.compute(meter("500", 0, "1000"), LastCompletion.NONE, state("1200", null),
                    TODAY);
            assertThat(r.nextDueMeterValue()).isEqualByComparingTo("1500");
            assertThat(r.projectedMeterDueDate()).isNull(); // rythme inconnu
            assertThat(r.effectiveDueDate()).isNull();
        }

        @Test
        void dueWhenTheValueIsReachedAndOverdueBeyond() {
            Result r = PreventiveSchedule.compute(meter("500", 0, "1000"), LastCompletion.NONE, state("1512.5", null),
                    TODAY);
            assertThat(r.due()).isTrue();
            assertThat(r.overdueMeterUnits()).isEqualByComparingTo("12.5");
            assertThat(r.overdue()).isTrue();
            assertThat(r.projectedMeterDueDate()).isEqualTo(TODAY);
            assertThat(r.reason()).isEqualTo(DueReason.METER);
        }

        @Test
        void leadTimeUsesTheAverageRate() {
            // Échéance 1500, rythme 16 h/j, anticipation 2 j : seuil 1468.
            assertThat(PreventiveSchedule.compute(meter("500", 2, "1000"), LastCompletion.NONE, state("1470", "16"),
                    TODAY).due()).isTrue();
            assertThat(PreventiveSchedule.compute(meter("500", 2, "1000"), LastCompletion.NONE, state("1460", "16"),
                    TODAY).due()).isFalse();
            // Sans rythme connu, seule la valeur atteinte déclenche.
            assertThat(PreventiveSchedule.compute(meter("500", 2, "1000"), LastCompletion.NONE, state("1499", null),
                    TODAY).due()).isFalse();
        }

        @Test
        void aMeterPlanNeedsAPositiveInterval() {
            assertThatThrownBy(() -> meter("0", 0, null)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class Mixed {

        private Rule mixed(int months, String interval) {
            return new Rule(TriggerType.MIXED, months, IntervalUnit.MONTH, new BigDecimal(interval), 0,
                    TODAY.minusMonths(1), new BigDecimal("1000"));
        }

        @Test
        void theMeterWinsWhenItIsReachedFirst() {
            Result r = PreventiveSchedule.compute(mixed(3, "500"), LastCompletion.NONE, state("1400", "20"), TODAY);
            assertThat(r.nextDueDate()).isEqualTo(TODAY.plusMonths(2));
            assertThat(r.projectedMeterDueDate()).isEqualTo(TODAY.plusDays(5));
            assertThat(r.effectiveDueDate()).isEqualTo(TODAY.plusDays(5));
            assertThat(r.reason()).isEqualTo(DueReason.METER);
            assertThat(r.due()).isFalse();
        }

        @Test
        void theCalendarWinsWhenTheMachineRunsLittle() {
            Result r = PreventiveSchedule.compute(mixed(1, "2000"), LastCompletion.NONE, state("1100", "1"), TODAY);
            assertThat(r.due()).isTrue();
            assertThat(r.reason()).isEqualTo(DueReason.CALENDAR);
            assertThat(r.overdueMeterUnits()).isEqualByComparingTo("0");
        }

        @Test
        void aCompletionResetsBothReferences() {
            Result r = PreventiveSchedule.compute(mixed(3, "500"),
                    new LastCompletion(TODAY.minusDays(1), new BigDecimal("1390")), state("1400", "20"), TODAY);
            assertThat(r.nextDueDate()).isEqualTo(TODAY.minusDays(1).plusMonths(3));
            assertThat(r.nextDueMeterValue()).isEqualByComparingTo("1890");
            assertThat(r.due()).isFalse();
        }
    }

    @Nested
    class Projection {

        @Test
        void calendarOccurrencesOverThreeMonths() {
            Rule rule = calendar(2, IntervalUnit.WEEK, 0, TODAY.minusDays(7));
            List<Occurrence> occ = PreventiveSchedule.project(rule, TODAY.plusDays(7), null, MeterState.NONE, TODAY,
                    TODAY, TODAY.plusMonths(3));
            assertThat(occ).extracting(Occurrence::date).containsExactly(TODAY.plusDays(7), TODAY.plusDays(21),
                    TODAY.plusDays(35), TODAY.plusDays(49), TODAY.plusDays(63), TODAY.plusDays(77));
            assertThat(occ).allMatch(o -> o.reason() == DueReason.CALENDAR && !o.overdue());
        }

        @Test
        void anOverdueOccurrenceIsDatedTodayAndTheNextOnesFollowFromIt() {
            Rule rule = calendar(1, IntervalUnit.MONTH, 0, TODAY.minusMonths(2));
            List<Occurrence> occ = PreventiveSchedule.project(rule, TODAY.minusMonths(1), null, MeterState.NONE, TODAY,
                    TODAY, TODAY.plusMonths(2));
            assertThat(occ.get(0)).isEqualTo(new Occurrence(TODAY, DueReason.CALENDAR, true));
            assertThat(occ).extracting(Occurrence::date).containsExactly(TODAY, TODAY.plusMonths(1), TODAY.plusMonths(2));
        }

        @Test
        void meterOccurrencesFollowTheAverageRate() {
            // 1000 h, 20 h/j, toutes les 500 h, échéance à 1200 : J+10, puis tous les 25 jours.
            List<Occurrence> occ = PreventiveSchedule.project(meter("500", 0, "700"), null, new BigDecimal("1200"),
                    state("1000", "20"), TODAY, TODAY, TODAY.plusDays(90));
            assertThat(occ).extracting(Occurrence::date).containsExactly(TODAY.plusDays(10), TODAY.plusDays(35),
                    TODAY.plusDays(60), TODAY.plusDays(85));
            assertThat(occ).allMatch(o -> o.reason() == DueReason.METER);
        }

        @Test
        void withoutRateOnlyAReachedMeterIsProjected() {
            List<Occurrence> reached = PreventiveSchedule.project(meter("500", 0, "700"), null, new BigDecimal("1200"),
                    state("1250", null), TODAY, TODAY, TODAY.plusDays(90));
            assertThat(reached).containsExactly(new Occurrence(TODAY, DueReason.METER, true));
            List<Occurrence> notReached = PreventiveSchedule.project(meter("500", 0, "700"), null,
                    new BigDecimal("1200"), state("1100", null), TODAY, TODAY, TODAY.plusDays(90));
            assertThat(notReached).isEmpty();
        }

        @Test
        void mixedTakesTheFirstReachedEachTime() {
            Rule rule = new Rule(TriggerType.MIXED, 1, IntervalUnit.MONTH, new BigDecimal("400"), 0, TODAY,
                    new BigDecimal("700"));
            // 10 h/j. Compteur atteint (1100) à J+10, avant le calendrier (J+31). Les deux repartent de
            // J+10 : calendrier au 16 janvier (J+41), compteur à 1500 h (J+50) → calendrier.
            List<Occurrence> occ = PreventiveSchedule.project(rule, TODAY.plusMonths(1), new BigDecimal("1100"),
                    state("1000", "10"), TODAY, TODAY, TODAY.plusDays(45));
            assertThat(occ).extracting(Occurrence::date).containsExactly(TODAY.plusDays(10), TODAY.plusDays(41));
            assertThat(occ).extracting(Occurrence::reason).containsExactly(DueReason.METER, DueReason.CALENDAR);
        }

        @Test
        void occurrencesBeforeTheWindowAreSkipped() {
            Rule rule = calendar(1, IntervalUnit.WEEK, 0, TODAY);
            List<Occurrence> occ = PreventiveSchedule.project(rule, TODAY.plusDays(7), null, MeterState.NONE, TODAY,
                    TODAY.plusDays(20), TODAY.plusDays(30));
            assertThat(occ).extracting(Occurrence::date).containsExactly(TODAY.plusDays(21), TODAY.plusDays(28));
        }
    }
}
