package ma.emsi.tbiblmakina.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * Garde-fou ENF-20 : le cookie du refresh token sans attribut Secure (démonstration en HTTP sur
 * le réseau local) n'est accepté qu'avec le profil « demo ». Dans tout autre profil, l'API refuse
 * de démarrer : une configuration de production ne peut pas l'activer par erreur.
 */
@Slf4j
@Component
public class InsecureCookieGuard {

    public static final String DEMO_PROFILE = "demo";

    public InsecureCookieGuard(SecurityProperties properties, Environment environment) {
        check(properties.refresh().allowInsecureCookie(), environment);
    }

    static void check(boolean allowInsecureCookie, Environment environment) {
        if (!allowInsecureCookie) {
            return;
        }
        if (!environment.acceptsProfiles(Profiles.of(DEMO_PROFILE))) {
            throw new IllegalStateException("app.security.refresh.allow-insecure-cookie=true is only allowed with the "
                    + "'demo' profile. A real deployment must use HTTPS and a Secure cookie.");
        }
        log.warn("DEMO: the refresh token cookie is sent WITHOUT the Secure attribute (DEMO_ALLOW_HTTP_COOKIE=true). "
                + "Never use this outside a local demonstration.");
    }
}
