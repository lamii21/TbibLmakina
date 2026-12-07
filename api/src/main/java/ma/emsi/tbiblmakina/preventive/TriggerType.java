package ma.emsi.tbiblmakina.preventive;

/** Déclencheur d'un plan préventif (EF-20, EF-21). */
public enum TriggerType {
    /** Tous les N jours, semaines ou mois. */
    CALENDAR,
    /** Toutes les N unités d'un compteur COUNTER (heures de marche, cycles). */
    METER,
    /** Calendrier ou compteur : le premier atteint. */
    MIXED;

    public boolean usesCalendar() {
        return this != METER;
    }

    public boolean usesMeter() {
        return this != CALENDAR;
    }
}
