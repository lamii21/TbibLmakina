package ma.emsi.tbiblmakina.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Connexion des opérateurs par matricule + PIN ({@code app.security.pin.*}, ADR 0008).
 *
 * @param sessionTtl       durée du refresh token d'une session PIN (portail opérateur)
 * @param maxFailuresPerIp échecs autorisés par adresse IP, toutes cibles confondues
 * @param ipWindow         fenêtre glissante de la limitation par IP
 */
@Validated
@ConfigurationProperties(prefix = "app.security.pin")
public record PinProperties(
        @NotNull Duration sessionTtl,
        @Min(1) int maxFailuresPerIp,
        @NotNull Duration ipWindow) {
}
