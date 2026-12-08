package ma.emsi.tbiblmakina.notification;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Notifications internes écrites dans la transaction métier ; relayées en push après le commit (EF-45). */
public record NotificationsCreated(List<UUID> recipients, NotificationType type, String entityType, UUID entityId,
        Map<String, Object> payload) {
}
