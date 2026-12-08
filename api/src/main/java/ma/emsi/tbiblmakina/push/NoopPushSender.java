package ma.emsi.tbiblmakina.push;

/** Firebase non configuré ({@code FIREBASE_CREDENTIALS_FILE} vide) : aucune notification push n'est envoyée. */
class NoopPushSender implements PushSender {

    @Override
    public Outcome send(String deviceToken, PushMessage message) {
        return Outcome.DISABLED;
    }

    @Override
    public boolean enabled() {
        return false;
    }
}
