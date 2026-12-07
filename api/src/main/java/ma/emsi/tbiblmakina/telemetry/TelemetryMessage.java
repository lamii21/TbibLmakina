package ma.emsi.tbiblmakina.telemetry;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Message de télémétrie d'une machine (ADR 0012). Les compteurs arrivent en incréments, la
 * température en valeur absolue. Champs inconnus ignorés (évolution du simulateur).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TelemetryMessage(UUID messageId, Instant ts, Boolean running, BigDecimal runHoursDelta,
        BigDecimal cyclesDelta, BigDecimal temperature) {

    /** Clés de {@code meters.telemetry_key} reçues en incrément. */
    public Map<String, BigDecimal> deltas() {
        Map<String, BigDecimal> deltas = new LinkedHashMap<>();
        if (runHoursDelta != null) {
            deltas.put("runHours", runHoursDelta);
        }
        if (cyclesDelta != null) {
            deltas.put("cycles", cyclesDelta);
        }
        return deltas;
    }

    /** Clés reçues en valeur absolue. */
    public Map<String, BigDecimal> values() {
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        if (temperature != null) {
            values.put("temperature", temperature);
        }
        return values;
    }
}
