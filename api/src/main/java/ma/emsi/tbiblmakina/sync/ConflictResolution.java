package ma.emsi.tbiblmakina.sync;

/** Décision du responsable sur un conflit. */
public enum ConflictResolution {
    /** Garder la valeur ou la décision du bureau (un ajout tardif est retiré, par suppression logique). */
    KEEP_SERVER,
    /** Appliquer la saisie du mobile (un ajout tardif est conservé). */
    TAKE_MOBILE
}
