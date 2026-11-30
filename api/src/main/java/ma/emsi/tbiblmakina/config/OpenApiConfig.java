package ma.emsi.tbiblmakina.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation OpenAPI (ENF-42) : /swagger-ui, bouton « Authorize » pour coller l'access token. */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI tbibLmakinaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TbibLmakina API")
                        .description("""
                                API de la GMAO TbibLmakina.

                                1. `POST /api/auth/login` (ajouter `X-Client: mobile` pour recevoir le refresh token dans le corps) ;
                                2. copier `accessToken` dans **Authorize** ;
                                3. les erreurs suivent la RFC 9457 (`application/problem+json`) avec un champ `code` stable.""")
                        .version("0.2.0"))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
