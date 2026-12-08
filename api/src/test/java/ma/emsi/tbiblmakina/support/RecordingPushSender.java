package ma.emsi.tbiblmakina.support;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import ma.emsi.tbiblmakina.push.PushMessage;
import ma.emsi.tbiblmakina.push.PushSender;

/** Remplace FCM dans les tests d'intégration : garde les envois, et peut déclarer un jeton invalide. */
public class RecordingPushSender implements PushSender {

    public record Sent(String token, PushMessage message) {
    }

    private final BlockingQueue<Sent> sent = new LinkedBlockingQueue<>();
    private volatile String invalidToken;

    @Override
    public Outcome send(String deviceToken, PushMessage message) {
        sent.add(new Sent(deviceToken, message));
        return deviceToken.equals(invalidToken) ? Outcome.INVALID_TOKEN : Outcome.SENT;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    public void declareInvalid(String token) {
        this.invalidToken = token;
    }

    /** Prochain envoi vers ce jeton (l'envoi est asynchrone, après le commit), ou null après le délai. */
    public Sent next(String token, long timeoutMillis) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            Sent s = sent.poll(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
            if (s != null && s.token().equals(token)) {
                return s;
            }
        }
        return null;
    }
}
