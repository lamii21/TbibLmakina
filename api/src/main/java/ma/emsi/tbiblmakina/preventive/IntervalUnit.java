package ma.emsi.tbiblmakina.preventive;

import java.time.LocalDate;

/** Unité de l'intervalle d'un plan par calendrier. */
public enum IntervalUnit {
    DAY, WEEK, MONTH;

    /** Ajoute {@code n} unités ; un mois ajouté au 31 janvier donne le dernier jour de février. */
    public LocalDate addTo(LocalDate date, long n) {
        return switch (this) {
            case DAY -> date.plusDays(n);
            case WEEK -> date.plusWeeks(n);
            case MONTH -> date.plusMonths(n);
        };
    }
}
