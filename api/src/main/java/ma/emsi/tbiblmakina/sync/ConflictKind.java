package ma.emsi.tbiblmakina.sync;

/** Nature d'un conflit de synchronisation non fusionnable automatiquement (§7.1, ADR 0015). */
public enum ConflictKind {
    /** Un champ simple modifié différemment au bureau et sur le mobile depuis la base du mobile. */
    FIELD,
    /** Une modification du mobile arrive alors que l'OT n'est plus modifiable (terminé, clôturé, annulé). */
    LATE_UPDATE,
    /** Le bureau est revenu en arrière (réouverture) depuis la base du mobile, qui allait plus loin. */
    STATUS_ROLLBACK,
    /** L'OT a été annulé au bureau pendant que le technicien y travaillait hors ligne. */
    CANCELLED_WORK,
    /** Temps ou photo ajouté après la clôture ou l'annulation : conservé, le responsable décide s'il compte. */
    LATE_ADDITION
}
