package ma.emsi.tbiblmakina.meter.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

/**
 * Réglage télémétrie d'un compteur (ADR 0011, 0012), corps complet : mesure MQTT reliée
 * ({@code runHours}, {@code cycles}, {@code temperature}… nulle = aucune) et seuils d'alerte,
 * réservés aux jauges.
 */
public record MeterTelemetryRequest(
        @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_]{0,31}$") String telemetryKey,
        BigDecimal alertLow,
        BigDecimal alertHigh,
        @NotNull Long version) {
}
