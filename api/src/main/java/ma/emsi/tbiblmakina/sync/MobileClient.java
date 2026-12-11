package ma.emsi.tbiblmakina.sync;

import ma.emsi.tbiblmakina.auth.ClientType;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** La requête courante vient-elle de l'application mobile ({@code X-Client: mobile}) ? */
public final class MobileClient {

    private MobileClient() {
    }

    public static boolean isMobile() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return "mobile".equalsIgnoreCase(attributes.getRequest().getHeader(ClientType.HEADER));
        }
        return false;
    }
}
