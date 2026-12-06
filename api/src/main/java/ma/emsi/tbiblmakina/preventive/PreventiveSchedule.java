package ma.emsi.tbiblmakina.preventive;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Échéances d'un plan préventif (EF-20 à EF-22, EF-24, ADR 0010). Classe pure, sans Spring ni
 * base : toutes les entrées sont passées en paramètres, la date du jour comprise (fuseau de
 * l'organisation, calculé par l'appelant).
 *
 * <ul>
 *   <li><b>Calendrier</b> : référence = dernière réalisation (ou date de départ du plan) ;
 *       échéance = référence + N jours / semaines / mois ; génération quand
 *       aujourd'hui ≥ échéance − délai d'anticipation.</li>
 *   <li><b>Compteur</b> : référence = valeur au dernier passage DONE (ou valeur de départ) ;
 *       échéance = référence + pas ; génération quand valeur courante ≥ échéance − rythme
 *       journalier × délai d'anticipation.</li>
 *   <li><b>Mixte</b> : le premier atteint ; une réalisation remet les deux références à zéro.</li>
 * </ul>
 */
public final class PreventiveSchedule {

    /** Nombre maximal d'occurrences projetées par plan (garde-fou de la charge prévisionnelle). */
    public static final int MAX_OCCURRENCES = 200;

    private PreventiveSchedule() {
    }

    /** Règle du plan. Les champs calendrier ou compteur sont nuls selon le déclencheur. */
    public record Rule(TriggerType trigger, Integer intervalValue, IntervalUnit intervalUnit,
            BigDecimal meterInterval, int leadTimeDays, LocalDate startDate, BigDecimal meterStartValue) {

        public Rule {
            Objects.requireNonNull(trigger);
            Objects.requireNonNull(startDate);
            if (trigger.usesCalendar() && (intervalValue == null || intervalValue <= 0 || intervalUnit == null)) {
                throw new IllegalArgumentException("A calendar plan needs a positive interval and a unit");
            }
            if (trigger.usesMeter() && (meterInterval == null || meterInterval.signum() <= 0)) {
                throw new IllegalArgumentException("A meter plan needs a positive meter interval");
            }
        }
    }

    /** Dernière réalisation (OT DONE ou CLÔTURÉ), ou {@link #NONE}. */
    public record LastCompletion(LocalDate date, BigDecimal meterValue) {
        public static final LastCompletion NONE = new LastCompletion(null, null);
    }

    /** État du compteur : valeur courante et rythme moyen par jour (nul si inconnu). */
    public record MeterState(BigDecimal currentValue, BigDecimal ratePerDay) {
        public static final MeterState NONE = new MeterState(null, null);

        boolean hasRate() {
            return ratePerDay != null && ratePerDay.signum() > 0;
        }
    }

    /** Ce qui a déclenché (ou déclenchera en premier) l'échéance. */
    public enum DueReason { CALENDAR, METER }

    /**
     * Résultat du calcul.
     *
     * @param nextDueDate échéance calendrier (nulle pour un plan par compteur)
     * @param nextDueMeterValue échéance compteur (nulle pour un plan par calendrier)
     * @param projectedMeterDueDate date à laquelle le compteur atteindra l'échéance au rythme moyen
     *        (aujourd'hui si elle est déjà atteinte ; nulle si le rythme est inconnu)
     * @param effectiveDueDate la première des deux échéances connues
     * @param overdueDays jours de retard sur l'échéance calendrier (0 si à l'heure)
     * @param overdueMeterUnits dépassement de l'échéance compteur (0 si non atteinte)
     * @param due le plan doit générer un OT maintenant (délai d'anticipation compris)
     * @param reason déclencheur de l'échéance effective
     */
    public record Result(LocalDate referenceDate, BigDecimal referenceMeterValue, LocalDate nextDueDate,
            BigDecimal nextDueMeterValue, LocalDate projectedMeterDueDate, LocalDate effectiveDueDate,
            long overdueDays, BigDecimal overdueMeterUnits, boolean due, DueReason reason) {

        public boolean overdue() {
            return overdueDays > 0 || (overdueMeterUnits != null && overdueMeterUnits.signum() > 0);
        }
    }

    /** Occurrence future (ou en retard, alors datée d'aujourd'hui) d'un plan. */
    public record Occurrence(LocalDate date, DueReason reason, boolean overdue) {
    }

    public static Result compute(Rule rule, LastCompletion last, MeterState meter, LocalDate today) {
        LastCompletion done = last == null ? LastCompletion.NONE : last;
        MeterState state = meter == null ? MeterState.NONE : meter;

        LocalDate referenceDate = null;
        LocalDate nextDueDate = null;
        long overdueDays = 0;
        boolean calendarDue = false;
        if (rule.trigger().usesCalendar()) {
            referenceDate = later(done.date(), rule.startDate());
            nextDueDate = rule.intervalUnit().addTo(referenceDate, rule.intervalValue());
            overdueDays = Math.max(0, ChronoUnit.DAYS.between(nextDueDate, today));
            calendarDue = !today.isBefore(nextDueDate.minusDays(rule.leadTimeDays()));
        }

        BigDecimal referenceValue = null;
        BigDecimal nextDueValue = null;
        BigDecimal overdueUnits = null;
        LocalDate projected = null;
        boolean meterDue = false;
        if (rule.trigger().usesMeter()) {
            referenceValue = max(done.meterValue(), rule.meterStartValue());
            if (referenceValue == null) {
                referenceValue = BigDecimal.ZERO;
            }
            nextDueValue = referenceValue.add(rule.meterInterval());
            BigDecimal current = state.currentValue() == null ? referenceValue : state.currentValue();
            overdueUnits = current.subtract(nextDueValue).max(BigDecimal.ZERO);
            BigDecimal threshold = state.hasRate()
                    ? nextDueValue.subtract(state.ratePerDay().multiply(BigDecimal.valueOf(rule.leadTimeDays())))
                    : nextDueValue;
            meterDue = current.compareTo(threshold) >= 0;
            projected = dateWhenReached(nextDueValue, current, state, today);
        }

        LocalDate effective = earliest(nextDueDate, projected);
        DueReason reason;
        if (calendarDue && meterDue) {
            // Les deux sont dus : le premier atteint (le compteur l'est au plus tard aujourd'hui).
            LocalDate meterDate = projected == null ? today : projected;
            reason = nextDueDate.isAfter(meterDate) ? DueReason.METER : DueReason.CALENDAR;
        } else if (calendarDue) {
            reason = DueReason.CALENDAR;
        } else if (meterDue) {
            reason = DueReason.METER;
        } else if (effective != null) {
            reason = effective.equals(nextDueDate) ? DueReason.CALENDAR : DueReason.METER;
        } else {
            reason = null;
        }
        return new Result(referenceDate, referenceValue, nextDueDate, nextDueValue, projected, effective, overdueDays,
                overdueUnits, calendarDue || meterDue, reason);
    }

    /**
     * Charge prévisionnelle (EF-24) : occurrences de {@code from} à {@code to} inclus. Chaque
     * occurrence suppose que l'entretien précédent est fait à sa date ; une occurrence en retard
     * est datée d'aujourd'hui. Les dates compteur sont projetées au rythme moyen.
     *
     * @param calendarNext prochaine échéance calendrier (nulle si non concerné)
     * @param meterNext prochaine échéance compteur (nulle si non concerné)
     */
    public static List<Occurrence> project(Rule rule, LocalDate calendarNext, BigDecimal meterNext, MeterState meter,
            LocalDate today, LocalDate from, LocalDate to) {
        MeterState state = meter == null ? MeterState.NONE : meter;
        BigDecimal current = state.currentValue() == null ? BigDecimal.ZERO : state.currentValue();
        List<Occurrence> result = new ArrayList<>();
        LocalDate cal = rule.trigger().usesCalendar() ? calendarNext : null;
        BigDecimal met = rule.trigger().usesMeter() ? meterNext : null;
        for (int i = 0; i < MAX_OCCURRENCES; i++) {
            LocalDate meterDate = met == null ? null : dateWhenReached(met, current, state, today);
            LocalDate occurrence = earliest(cal, meterDate);
            if (occurrence == null) {
                break;
            }
            DueReason reason = occurrence.equals(cal) ? DueReason.CALENDAR : DueReason.METER;
            boolean overdue = occurrence.isBefore(today)
                    || (i == 0 && reason == DueReason.METER && current.compareTo(met) > 0);
            LocalDate date = occurrence.isBefore(today) ? today : occurrence;
            if (date.isAfter(to)) {
                break;
            }
            if (!date.isBefore(from)) {
                result.add(new Occurrence(date, reason, overdue));
            }
            // L'entretien est supposé fait à cette date : les deux références repartent de là.
            if (cal != null) {
                cal = rule.intervalUnit().addTo(date, rule.intervalValue());
            }
            if (met != null) {
                BigDecimal valueThen = valueAt(date, today, current, state);
                met = valueThen.add(rule.meterInterval());
                if (!state.hasRate() && cal == null) {
                    break; // sans rythme connu, on ne sait pas quand la suivante arrivera
                }
            }
        }
        return result;
    }

    /** Date à laquelle le compteur atteindra {@code target} ; aujourd'hui si c'est déjà fait. */
    static LocalDate dateWhenReached(BigDecimal target, BigDecimal current, MeterState state, LocalDate today) {
        if (current.compareTo(target) >= 0) {
            return today;
        }
        if (!state.hasRate()) {
            return null;
        }
        long days = target.subtract(current).divide(state.ratePerDay(), 0, RoundingMode.CEILING).longValueExact();
        return today.plusDays(days);
    }

    /** Valeur projetée du compteur à une date future, au rythme moyen. */
    static BigDecimal valueAt(LocalDate date, LocalDate today, BigDecimal current, MeterState state) {
        if (!state.hasRate() || !date.isAfter(today)) {
            return current;
        }
        return current.add(state.ratePerDay().multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(today, date))));
    }

    private static LocalDate later(LocalDate a, LocalDate b) {
        if (a == null) {
            return b;
        }
        return b == null || a.isAfter(b) ? a : b;
    }

    private static LocalDate earliest(LocalDate a, LocalDate b) {
        if (a == null) {
            return b;
        }
        return b == null || a.isBefore(b) ? a : b;
    }

    private static BigDecimal max(BigDecimal a, BigDecimal b) {
        if (a == null) {
            return b;
        }
        return b == null ? a : a.max(b);
    }
}
