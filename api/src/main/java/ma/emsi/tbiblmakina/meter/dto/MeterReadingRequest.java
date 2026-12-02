package ma.emsi.tbiblmakina.meter.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Saisie d'un relevé. {@code id} (UUID v7) facultatif : s'il est fourni, renvoyer la même
 * requête ne crée pas de doublon (file d'opérations hors ligne du mobile). {@code readAt}
 * absent = maintenant.
 */
public record MeterReadingRequest(
        UUID id,
        @NotNull @Digits(integer = 11, fraction = 3) BigDecimal value,
        Instant readAt) {
}
