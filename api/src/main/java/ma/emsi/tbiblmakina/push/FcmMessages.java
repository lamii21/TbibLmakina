package ma.emsi.tbiblmakina.push;

import java.util.LinkedHashMap;
import java.util.Map;

/** Corps d'un message FCM HTTP v1 (classe pure, testée sans réseau). */
final class FcmMessages {

    static final String URGENT_CHANNEL = "tbl_urgent";
    static final String DEFAULT_CHANNEL = "tbl_default";

    private FcmMessages() {
    }

    static Map<String, Object> body(String deviceToken, PushMessage message) {
        Map<String, Object> notification = new LinkedHashMap<>();
        notification.put("title", message.title());
        notification.put("body", message.body());
        Map<String, Object> androidNotification = new LinkedHashMap<>();
        androidNotification.put("channel_id", message.urgent() ? URGENT_CHANNEL : DEFAULT_CHANNEL);
        Map<String, Object> android = new LinkedHashMap<>();
        android.put("priority", message.urgent() ? "HIGH" : "NORMAL");
        android.put("notification", androidNotification);
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("token", deviceToken);
        msg.put("notification", notification);
        msg.put("data", message.data());
        msg.put("android", android);
        return Map.of("message", msg);
    }

    /**
     * Jeton à oublier : 404 {@code UNREGISTERED} (application désinstallée) ou 400 sur un jeton mal formé.
     * Les autres erreurs (quota, panne FCM) ne retirent pas l'appareil.
     */
    static PushSender.Outcome outcome(int status, String responseBody) {
        if (status >= 200 && status < 300) {
            return PushSender.Outcome.SENT;
        }
        String body = responseBody == null ? "" : responseBody;
        if (status == 404 || body.contains("UNREGISTERED")
                || (status == 400 && body.toLowerCase().contains("registration token"))) {
            return PushSender.Outcome.INVALID_TOKEN;
        }
        return PushSender.Outcome.FAILED;
    }
}
