package ma.emsi.tbiblmakina.auth;

/**
 * Type de client, déterminé par l'en-tête {@code X-Client}.
 * WEB (défaut) : refresh token en cookie HttpOnly, durée 7 jours.
 * MOBILE ({@code X-Client: mobile}) : refresh token dans le corps de la réponse, durée 30 jours.
 */
public enum ClientType {
    WEB,
    MOBILE;

    public static final String HEADER = "X-Client";

    public static ClientType fromHeader(String headerValue) {
        return headerValue != null && headerValue.trim().equalsIgnoreCase("mobile") ? MOBILE : WEB;
    }
}
