package ma.emsi.tbiblmakina.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Paramètres de sécurité ({@code app.security.*} dans application.yml). */
@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Refresh refresh,
        @Valid @NotNull Lockout lockout,
        @NotNull List<String> corsAllowedOrigins) {

    /** Access token JWT signé HS256 ; secret d'au moins 32 octets. */
    public record Jwt(
            @NotBlank @Size(min = 32, message = "must be at least 32 characters") String secret,
            @NotBlank String issuer,
            @NotNull Duration accessTokenTtl) {
    }

    /**
     * Refresh token opaque. Web : cookie HttpOnly. Mobile (en-tête X-Client: mobile) : corps de
     * la réponse, stocké par l'app dans flutter_secure_storage.
     *
     * <p>{@code allowInsecureCookie} retire l'attribut Secure du cookie, pour une démonstration en
     * HTTP sur le réseau local. Faux par défaut ; il n'est accepté qu'avec le profil « demo »
     * ({@link InsecureCookieGuard} bloque le démarrage sinon). Un vrai déploiement se fait en HTTPS.
     */
    public record Refresh(
            @NotNull Duration webTtl,
            @NotNull Duration mobileTtl,
            @NotBlank String cookieName,
            @NotBlank String cookiePath,
            boolean allowInsecureCookie) {
    }

    public record Lockout(@Min(1) int maxAttempts, @NotNull Duration duration) {
    }
}
