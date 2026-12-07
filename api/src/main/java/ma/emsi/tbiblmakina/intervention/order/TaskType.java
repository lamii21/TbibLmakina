package ma.emsi.tbiblmakina.intervention.order;

/** Type d'une étape de gamme opératoire (EF-23), dans le plan et copiée dans l'OT. */
public enum TaskType {
    /** Case à cocher. */
    CHECK,
    /** Valeur mesurée, avec unité et seuils min/max facultatifs ; hors seuil = signalée en rouge. */
    MEASURE,
    /** Photo obligatoire. */
    PHOTO
}
