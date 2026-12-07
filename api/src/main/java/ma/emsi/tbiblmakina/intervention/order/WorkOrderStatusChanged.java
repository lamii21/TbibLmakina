package ma.emsi.tbiblmakina.intervention.order;

import java.util.UUID;

/**
 * Publié dans la transaction de tout changement de statut d'un OT par
 * {@link WorkOrderService#transition}. Le module Stock s'en sert pour libérer les réservations
 * à l'annulation et à la clôture (EF-33), sans que le module Interventions dépende du stock.
 */
public record WorkOrderStatusChanged(UUID workOrderId, WorkOrderStatus from, WorkOrderStatus to) {
}
