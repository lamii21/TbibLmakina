package ma.emsi.tbiblmakina.push;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.notification.NotificationType;
import org.junit.jupiter.api.Test;

/** EF-45 : textes FR/AR des push, priorité Android et lecture des réponses FCM, sans réseau. */
class PushMessagesTest {

    private static final UUID WO = UUID.fromString("01938000-0000-7000-8000-000000000001");

    private static Map<String, Object> payload(String priority) {
        return Map.of("number", "OT-2026-000042", "title", "Roulements de broche", "equipmentCode", "CAS-TRN-03",
                "priority", priority);
    }

    @Test
    void anUrgentAssignmentGoesOnTheUrgentChannelInTheRecipientLanguage() {
        PushMessage fr = PushTexts.of(NotificationType.WORK_ORDER_ASSIGNED, WO, payload("HIGH"), "fr").orElseThrow();
        assertThat(fr.title()).isEqualTo("OT urgent : OT-2026-000042");
        assertThat(fr.body()).isEqualTo("Roulements de broche — CAS-TRN-03");
        assertThat(fr.urgent()).isTrue();
        assertThat(fr.data()).containsEntry("workOrderId", WO.toString()).containsEntry("type", "WORK_ORDER_ASSIGNED");

        PushMessage ar = PushTexts.of(NotificationType.WORK_ORDER_ASSIGNED, WO, payload("CRITICAL"), "ar").orElseThrow();
        assertThat(ar.title()).isEqualTo("أمر عمل عاجل: OT-2026-000042");

        PushMessage normal = PushTexts.of(NotificationType.WORK_ORDER_ASSIGNED, WO, payload("MEDIUM"), "fr")
                .orElseThrow();
        assertThat(normal.title()).isEqualTo("Nouvel OT : OT-2026-000042");
        assertThat(normal.urgent()).isFalse();
    }

    @Test
    void backOfficeNotificationsAreNotPushed() {
        assertThat(PushTexts.of(NotificationType.STOCK_BELOW_MINIMUM, WO, Map.of(), "fr")).isEmpty();
        assertThat(PushTexts.of(NotificationType.WORK_REQUEST_CREATED, WO, Map.of(), "fr")).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void theFcmBodyCarriesTheChannelAndPriority() {
        PushMessage message = new PushMessage("t", "b", Map.of("k", "v"), true);
        Map<String, Object> msg = (Map<String, Object>) FcmMessages.body("tok", message).get("message");
        assertThat(msg).containsEntry("token", "tok").containsEntry("data", Map.of("k", "v"));
        Map<String, Object> android = (Map<String, Object>) msg.get("android");
        assertThat(android).containsEntry("priority", "HIGH");
        assertThat((Map<String, Object>) android.get("notification")).containsEntry("channel_id", "tbl_urgent");

        Map<String, Object> normal = (Map<String, Object>) FcmMessages
                .body("tok", new PushMessage("t", "b", Map.of(), false)).get("message");
        assertThat((Map<String, Object>) normal.get("android")).containsEntry("priority", "NORMAL");
    }

    @Test
    void onlyAnUnregisteredOrMalformedTokenIsForgotten() {
        assertThat(FcmMessages.outcome(200, "{}")).isEqualTo(PushSender.Outcome.SENT);
        assertThat(FcmMessages.outcome(404, "{\"error\":{\"status\":\"NOT_FOUND\",\"details\":[{\"errorCode\":\"UNREGISTERED\"}]}}"))
                .isEqualTo(PushSender.Outcome.INVALID_TOKEN);
        assertThat(FcmMessages.outcome(400, "The registration token is not a valid FCM registration token"))
                .isEqualTo(PushSender.Outcome.INVALID_TOKEN);
        assertThat(FcmMessages.outcome(429, "QUOTA_EXCEEDED")).isEqualTo(PushSender.Outcome.FAILED);
        assertThat(FcmMessages.outcome(503, "")).isEqualTo(PushSender.Outcome.FAILED);
    }
}
