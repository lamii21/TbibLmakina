package ma.emsi.tbiblmakina.push;

/** Envoi d'une notification push à un téléphone (EF-45). Firebase est facultatif : sans lui, rien n'est envoyé. */
public interface PushSender {

    enum Outcome { SENT, INVALID_TOKEN, FAILED, DISABLED }

    Outcome send(String deviceToken, PushMessage message);

    /** Faux si Firebase n'est pas configuré : la GMAO fonctionne alors sans push (cloche et synchro seulement). */
    boolean enabled();
}
