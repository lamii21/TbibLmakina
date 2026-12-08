package ma.emsi.tbiblmakina.push;

import java.util.Map;

/**
 * Notification push prête à envoyer. {@code urgent} : priorité haute Android et canal « urgent » de l'application
 * mobile (OT de priorité HIGH ou CRITICAL). {@code data} : clés lues par l'application pour ouvrir le bon écran.
 */
public record PushMessage(String title, String body, Map<String, String> data, boolean urgent) {
}
