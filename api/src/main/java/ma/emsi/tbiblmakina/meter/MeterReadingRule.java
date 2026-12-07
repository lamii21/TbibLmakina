package ma.emsi.tbiblmakina.meter;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import org.springframework.http.HttpStatus;

/**
 * Règle des relevés de compteur (EF-06), sans dépendance : testable unitairement.
 *
 * <ul>
 *   <li>Un relevé ne peut pas être daté dans le futur (tolérance de 5 min pour les horloges
 *       de téléphone légèrement en avance).</li>
 *   <li>Compteur cumulatif (COUNTER) : la valeur doit être ≥ au relevé précédent dans le temps
 *       et ≤ au relevé suivant (saisie antidatée, par exemple synchronisée après une période
 *       hors ligne). Une jauge (GAUGE) n'est pas soumise à cette règle.</li>
 *   <li>Un relevé COUNTER au moins aussi récent que la valeur courante ne peut pas lui être
 *       inférieur (valeur avancée par la télémétrie, ADR 0012).</li>
 * </ul>
 */
public final class MeterReadingRule {

    public static final Duration CLOCK_SKEW_TOLERANCE = Duration.ofMinutes(5);

    private MeterReadingRule() {
    }

    public static void check(MeterKind kind, BigDecimal value, Instant readAt, Instant now,
            MeterReading previous, MeterReading next) {
        check(kind, value, readAt, now, previous, next, null, null);
    }

    /**
     * Variante qui tient compte de la valeur courante du compteur : la télémétrie la fait avancer
     * entre deux relevés persistés (ADR 0012), et un relevé plus récent ne peut pas descendre en
     * dessous.
     */
    public static void check(MeterKind kind, BigDecimal value, Instant readAt, Instant now,
            MeterReading previous, MeterReading next, BigDecimal currentValue, Instant currentAt) {
        if (readAt.isAfter(now.plus(CLOCK_SKEW_TOLERANCE))) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.METER_READING_IN_FUTURE,
                    "A reading cannot be dated in the future");
        }
        if (kind != MeterKind.COUNTER) {
            return;
        }
        if (previous != null && value.compareTo(previous.getValue()) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.METER_READING_DECREASING,
                    "A counter reading cannot be lower than the previous one",
                    Map.of("previousValue", previous.getValue(), "previousReadAt", previous.getReadAt()));
        }
        if (next != null && value.compareTo(next.getValue()) > 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.METER_READING_DECREASING,
                    "A back-dated counter reading cannot be higher than the following one",
                    Map.of("nextValue", next.getValue(), "nextReadAt", next.getReadAt()));
        }
        if (currentValue != null && currentAt != null && !readAt.isBefore(currentAt)
                && value.compareTo(currentValue) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.METER_READING_DECREASING,
                    "A counter reading cannot be lower than the current value",
                    Map.of("previousValue", currentValue, "previousReadAt", currentAt));
        }
    }
}
