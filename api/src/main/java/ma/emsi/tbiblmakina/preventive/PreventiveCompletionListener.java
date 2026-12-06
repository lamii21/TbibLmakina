package ma.emsi.tbiblmakina.preventive;

import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.intervention.order.PreventiveWorkOrderTransitioned;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderRepository;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;
import ma.emsi.tbiblmakina.meter.MeterService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Réalisation d'un OT préventif (ADR 0010) : au passage DONE, la valeur du compteur du plan est
 * figée sur l'OT (référence de la prochaine échéance compteur) ; à chaque changement de statut,
 * l'échéance du plan est recalculée. S'exécute dans la transaction du changement de statut.
 */
@Component
@RequiredArgsConstructor
public class PreventiveCompletionListener {

    private final PreventivePlanRepository planRepository;
    private final PreventivePlanService planService;
    private final WorkOrderRepository workOrderRepository;
    private final MeterService meterService;

    @EventListener
    public void onTransition(PreventiveWorkOrderTransitioned event) {
        PreventivePlan plan = planRepository.findById(event.planId()).orElse(null);
        if (plan == null) {
            return; // plan supprimé depuis la génération
        }
        if (event.to() == WorkOrderStatus.DONE && plan.getTriggerType().usesMeter() && plan.getMeterId() != null) {
            MeterService.Snapshot snapshot = meterService.snapshot(plan.getMeterId());
            if (snapshot != null) {
                workOrderRepository.findById(event.workOrderId()).ifPresent(wo -> {
                    wo.setMeterValueAtCompletion(snapshot.value());
                    wo.setCompletionReadingId(snapshot.readingId());
                });
                workOrderRepository.flush();
            }
        }
        planService.refreshSchedule(plan);
    }
}
