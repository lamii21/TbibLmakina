package ma.emsi.tbiblmakina.intervention.order;

import java.util.UUID;

/**
 * Publié, dans la transaction du changement de statut, quand un OT préventif change de statut.
 * Le module préventif s'en sert pour figer la valeur du compteur au passage DONE et recalculer
 * l'échéance du plan (ADR 0010), sans que le module Interventions dépende du module préventif.
 */
public record PreventiveWorkOrderTransitioned(UUID workOrderId, UUID planId, WorkOrderStatus from,
        WorkOrderStatus to) {
}
