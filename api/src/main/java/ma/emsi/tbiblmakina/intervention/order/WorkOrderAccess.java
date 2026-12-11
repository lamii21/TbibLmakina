package ma.emsi.tbiblmakina.intervention.order;

import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Actor;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.Permission;
import ma.emsi.tbiblmakina.sync.MobileClient;
import org.springframework.jdbc.core.JdbcTemplate;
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
    private final JdbcTemplate jdbc;

    /**
     * Accès pour un ajout seul (temps, photo, pièce) : OT lisible, ou OT dont le technicien a été retiré APRÈS sa
     * saisie hors ligne ({@code removedAt} non nul, ADR 0015). Le retrait est connu par la trace de
     * {@code sync_tombstones}.
     */
    public record AdditionAccess(WorkOrder workOrder, Instant removedAt) {

        public boolean removed() {
            return removedAt != null;
        }
    }

    /**
     * Un technicien retiré de l'OT voit encore accepter, depuis le mobile, ses ajouts saisis avant le retrait
     * ({@code occurredAt} corrigé de l'écart d'horloge, strictement antérieur à la trace) : ils deviennent des
     * conflits « ajout tardif ». Un ajout daté après le retrait, ou sans heure, reste un 404.
     */
    public AdditionAccess forAddition(UUID id, Instant occurredAt) {
        WorkOrder workOrder = workOrderRepository.findWithEquipmentById(id)
                .orElseThrow(() -> ApiException.notFound("WorkOrder", id));
        if (canRead(workOrder)) {
            return new AdditionAccess(workOrder, null);
        }
        UUID me = CurrentUser.id().orElse(null);
        if (me == null || occurredAt == null || !MobileClient.isMobile()
                || !CurrentUser.has(Permission.WORK_ORDER_UPDATE_ASSIGNED)) {
            throw ApiException.notFound("WorkOrder", id);
        }
        Instant removedAt = jdbc.query("""
                SELECT max(changed_at) FROM sync_tombstones
                WHERE entity = 'WORK_ORDER_ASSIGNMENT' AND entity_id = ? AND user_id = ?
                """, rs -> rs.next() && rs.getTimestamp(1) != null ? rs.getTimestamp(1).toInstant() : null, id, me);
        if (removedAt == null || !occurredAt.isBefore(removedAt)) {
            throw ApiException.notFound("WorkOrder", id);
        }
        return new AdditionAccess(workOrder, removedAt);
    }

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
