package ma.emsi.tbiblmakina.intervention.order;

/**
 * Statuts d'un OT (EF-14) : Nouveau, Planifié, En cours, En attente de pièce, Terminé, Clôturé,
 * Annulé. Les transitions autorisées sont dans {@link WorkOrderStateMachine}.
 */
public enum WorkOrderStatus {
    NEW, PLANNED, IN_PROGRESS, WAITING_PARTS, DONE, CLOSED, CANCELLED
}
