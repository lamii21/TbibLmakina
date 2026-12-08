package ma.emsi.tbiblmakina.stock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderRepository;
import ma.emsi.tbiblmakina.notification.NotificationRepository;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.stock.MovementDtos.WorkOrderMovementRequest;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Écart de stock (ADR 0014). Une sortie saisie hors ligne sur le mobile peut être refusée au retour du réseau
 * (409 {@code INSUFFICIENT_STOCK}) : la pièce a pourtant été prise physiquement. Les magasiniers sont prévenus,
 * avec l'OT et la pièce, pour régulariser par un ajustement d'inventaire. Le refus a déjà annulé la transaction
 * du mouvement : la notification est écrite dans une transaction à elle. Un rejeu du même mouvement (même id
 * client) ne crée pas de seconde notification.
 */
@Component
@RequiredArgsConstructor
public class StockDiscrepancyNotifier {

    private final PartRepository partRepository;
    private final WorkOrderRepository workOrderRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    @Transactional
    public void refusedIssue(UUID workOrderId, WorkOrderMovementRequest request, ApiException refusal) {
        if (request.id() != null && notificationRepository.existsByTypeAndMovementId(
                NotificationType.STOCK_DISCREPANCY.name(), request.id().toString())) {
            return;
        }
        Part part = partRepository.findById(request.partId()).orElse(null);
        if (part == null) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        if (request.id() != null) {
            payload.put("movementId", request.id().toString());
        }
        payload.put("partReference", part.getReference());
        payload.put("partName", part.getName());
        payload.put("unit", part.getUnit());
        payload.put("requested", request.quantity());
        payload.put("quantityAvailable", refusal.getProperties().get("quantityAvailable"));
        payload.put("workOrderId", workOrderId.toString());
        workOrderRepository.findById(workOrderId).ifPresent(wo -> payload.put("workOrderNumber", wo.getNumber()));
        payload.put("occurredAt", request.occurredAt());
        CurrentUser.id().flatMap(userRepository::findById)
                .ifPresent(u -> payload.put("technicianName", u.fullName()));
        List<UUID> storekeepers = userRepository.findActiveWithRole(RoleCode.STOREKEEPER).stream()
                .map(User::getId).toList();
        notificationService.notify(storekeepers, NotificationType.STOCK_DISCREPANCY, "Part", part.getId(), payload);
    }
}
