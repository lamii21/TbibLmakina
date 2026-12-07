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
    ALERT_RAISED
}
