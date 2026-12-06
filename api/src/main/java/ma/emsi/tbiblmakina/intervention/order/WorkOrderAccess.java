package ma.emsi.tbiblmakina.intervention.order;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Actor;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.Permission;
import org.springframework.stereotype.Component;

/**
 * Règle « les siens » (§3.1, docs/CONTRIBUTING.md) appliquée dans le service : un technicien
 * (WORK_ORDER_READ_ASSIGNED / UPDATE_ASSIGNED) ne lit et ne modifie que les OT qui lui sont
 * affectés. Un OT non affecté est rapporté comme inexistant (404) pour ne pas révéler son existence.
 */
@Component
@RequiredArgsConstructor
public class WorkOrderAccess {

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderAssignmentRepository assignmentRepository;

    /** OT lisible par l'utilisateur courant, équipement chargé ; 404 sinon. */
    public WorkOrder readable(UUID id) {
        WorkOrder workOrder = workOrderRepository.findWithEquipmentById(id)
                .orElseThrow(() -> ApiException.notFound("WorkOrder", id));
        if (!canRead(workOrder)) {
            throw ApiException.notFound("WorkOrder", id);
        }
        return workOrder;
    }

    public boolean canRead(WorkOrder workOrder) {
        return CurrentUser.has(Permission.WORK_ORDER_READ_ALL)
                || (CurrentUser.has(Permission.WORK_ORDER_READ_ASSIGNED) && isAssigned(workOrder.getId()));
    }

    /** L'utilisateur courant est-il affecté à cet OT ? */
    public boolean isAssigned(UUID workOrderId) {
        return CurrentUser.id().map(me -> assignmentRepository.existsByWorkOrderIdAndTechnicianId(workOrderId, me))
                .orElse(false);
    }

    /** Droits de l'utilisateur courant sur cet OT, pour la machine à états. */
    public Actor actor(WorkOrder workOrder) {
        return actor(isAssigned(workOrder.getId()));
    }

    public static Actor actor(boolean assigned) {
        boolean manage = CurrentUser.has(Permission.WORK_ORDER_UPDATE_ALL);
        boolean execute = manage || (CurrentUser.has(Permission.WORK_ORDER_UPDATE_ASSIGNED) && assigned);
        boolean validate = CurrentUser.has(Permission.WORK_ORDER_VALIDATE);
        return new Actor(manage, execute, validate);
    }
}
