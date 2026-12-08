package ma.emsi.tbiblmakina.push;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import ma.emsi.tbiblmakina.notification.NotificationType;

/**
 * Textes des notifications push, dans la langue préférée du destinataire (fr ou ar). Les numéros et codes
 * restent en chiffres latins. Seuls les types utiles au technicien sur le terrain sont poussés (EF-45) : les
 * autres restent dans la cloche du back-office.
 */
final class PushTexts {

    private PushTexts() {
    }

    static Optional<PushMessage> of(NotificationType type, UUID entityId, Map<String, Object> payload,
            String language) {
        if (type != NotificationType.WORK_ORDER_ASSIGNED) {
            return Optional.empty();
        }
        boolean arabic = "ar".equals(language);
        String priority = String.valueOf(payload.get("priority"));
        boolean urgent = "HIGH".equals(priority) || "CRITICAL".equals(priority);
        String number = String.valueOf(payload.get("number"));
        String title = arabic
                ? (urgent ? "أمر عمل عاجل: " : "أمر عمل جديد: ") + number
                : (urgent ? "OT urgent : " : "Nouvel OT : ") + number;
        String body = payload.get("title") + " — " + payload.get("equipmentCode");
        Map<String, String> data = new LinkedHashMap<>();
        data.put("type", type.name());
        data.put("workOrderId", entityId.toString());
        data.put("number", number);
        data.put("priority", priority);
        return Optional.of(new PushMessage(title, body, data, urgent));
    }
}
