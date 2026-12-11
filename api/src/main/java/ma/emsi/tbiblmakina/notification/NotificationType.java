package ma.emsi.tbiblmakina.notification;

public enum NotificationType {
    /** Au responsable maintenance : un opérateur a signalé une panne (EF-10). */
    WORK_REQUEST_CREATED,
    /** Au demandeur : sa DI a été rejetée, avec le motif (EF-11). */
    WORK_REQUEST_REJECTED,
    /** Au technicien : un OT lui a été affecté (EF-13). */
    WORK_ORDER_ASSIGNED,
    /** Aux responsables du site : un OT préventif a été généré sans technicien par défaut (EF-22). */
    PREVENTIVE_WORK_ORDER_GENERATED,
    /** Aux responsables du site : une mesure a franchi un seuil d'alerte (EI-15, ADR 0011). */
    ALERT_RAISED,
    /** Aux magasiniers : le disponible d'une pièce est passé sous son seuil minimum (EF-32). */
    STOCK_BELOW_MINIMUM,
    /** Aux responsables du site : le magasinier a transféré une réservation de l'OT vers un autre (EF-33). */
    WORK_ORDER_RESERVATION_TRANSFERRED,
    /**
     * Aux magasiniers : une sortie saisie sur le mobile hors ligne a été refusée au retour du réseau
     * (stock insuffisant) ; écart à régulariser par un ajustement d'inventaire (ADR 0014).
     */
    STOCK_DISCREPANCY,
    /**
     * Aux responsables du site : une saisie du mobile hors ligne n'a pas pu être fusionnée automatiquement
     * (§7.1, ADR 0015) ; la décision est à prendre dans « Conflits de synchronisation ».
     */
    SYNC_CONFLICT
}
