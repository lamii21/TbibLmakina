package ma.emsi.tbiblmakina.intervention.request;

/**
 * Canal de signalement. VOICE et WHATSAPP sont réservés aux fonctionnalités innovantes ; IOT n'est
 * produit que par une alerte de seuil (ADR 0011), jamais accepté sur POST /api/work-requests.
 */
public enum WorkRequestSource {
    QR, WEB, MOBILE, VOICE, WHATSAPP, IOT
}
