package ma.emsi.tbiblmakina.stock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Alerte sous le seuil (EF-32). Quand le disponible d'une pièce passe de « au moins le seuil » à
 * « sous le seuil » (mouvement, réservation), dans la même transaction et sous le verrou de la
 * pièce : notification aux magasiniers et demande d'achat brouillon, sauf si une demande est déjà
 * ouverte. On ne prévient qu'au franchissement, pas à chaque mouvement sous le seuil.
 */
@Component
@RequiredArgsConstructor
public class StockThresholdWatcher {

    private final PartRepository partRepository;
    private final PurchaseRequestService purchaseRequestService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    @EventListener
    public void onStockLevelChanged(StockLevelChanged event) {
        Part part = partRepository.findById(event.partId()).orElse(null);
        if (part == null || part.getMinStock().signum() <= 0) {
            return;
        }
        boolean wasAbove = event.availableBefore().compareTo(part.getMinStock()) >= 0;
        boolean isBelow = event.availableAfter().compareTo(part.getMinStock()) < 0;
        if (!wasAbove || !isBelow) {
            return;
        }
        Optional<PurchaseRequest> request = purchaseRequestService.openAutomatic(part);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("partReference", part.getReference());
        payload.put("partName", part.getName());
        payload.put("unit", part.getUnit());
        payload.put("quantityAvailable", event.availableAfter());
        payload.put("minStock", part.getMinStock());
        request.ifPresent(pr -> payload.put("purchaseRequestNumber", pr.getNumber()));
        List<java.util.UUID> storekeepers = userRepository.findActiveWithRole(RoleCode.STOREKEEPER).stream()
                .map(User::getId).toList();
        notificationService.notify(storekeepers, NotificationType.STOCK_BELOW_MINIMUM, "Part", part.getId(), payload);
    }
}
