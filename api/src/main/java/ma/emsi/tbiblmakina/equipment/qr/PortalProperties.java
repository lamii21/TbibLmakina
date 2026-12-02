package ma.emsi.tbiblmakina.equipment.qr;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Portail opérateur ({@code app.portal.*}). {@code baseUrl} doit être joignable depuis un
 * téléphone : docker compose la construit à partir de PUBLIC_HOST (ADR 0006).
 */
@Validated
@ConfigurationProperties(prefix = "app.portal")
public record PortalProperties(@NotBlank String baseUrl) {
}
