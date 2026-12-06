package ma.emsi.tbiblmakina.telemetry;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.preventive.PreventiveTestSupport;
import ma.emsi.tbiblmakina.user.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Fixtures de la télémétrie et des alertes (ADR 0011, 0012). */
public abstract class TelemetryTestSupport extends PreventiveTestSupport {

    @Autowired
    protected TelemetryPipeline pipeline;

    /** Machine reliée à la télémétrie : heures de marche (COUNTER) et température (GAUGE, seuil haut 80 °C). */
    protected record Machine(UUID equipmentId, String code, UUID hours, UUID temperature) {
    }

    protected Machine machine(User manager) throws Exception {
        UUID equipmentId = equipment(manager, "B");
        UUID hours = counter(manager, equipmentId);
        UUID temperature = meter(manager, equipmentId, "Température", "GAUGE", "°C");
        telemetry(manager, hours, "runHours", null, null).andExpect(status().isOk());
        telemetry(manager, temperature, "temperature", null, new BigDecimal("80")).andExpect(status().isOk());
        String code = jdbcTemplate.queryForObject("SELECT code FROM equipment WHERE id = ?", String.class, equipmentId);
        return new Machine(equipmentId, code, hours, temperature);
    }

    protected ResultActions telemetry(User user, UUID meterId, String key, BigDecimal low, BigDecimal high)
            throws Exception {
        Long version = jdbcTemplate.queryForObject("SELECT version FROM meters WHERE id = ?", Long.class, meterId);
        Map<String, Object> body = new HashMap<>();
        body.put("telemetryKey", key);
        body.put("alertLow", low);
        body.put("alertHigh", high);
        body.put("version", version);
        return mvc.perform(put("/api/meters/" + meterId + "/telemetry").header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    protected static TelemetryMessage message(Instant ts, String runHoursDelta, String temperature) {
        return new TelemetryMessage(UuidV7.generate(), ts, true,
                runHoursDelta == null ? null : new BigDecimal(runHoursDelta), null,
                temperature == null ? null : new BigDecimal(temperature));
    }

    protected TelemetryIngestService.Result send(Machine machine, Instant ts, String runHoursDelta, String temperature) {
        return pipeline.handle(machine.code(), message(ts, runHoursDelta, temperature));
    }

    protected BigDecimal currentValue(UUID meterId) {
        return jdbcTemplate.queryForObject("SELECT current_value FROM meters WHERE id = ?", BigDecimal.class, meterId);
    }

    protected int iotReadings(UUID meterId) {
        return jdbcTemplate.queryForObject(
                "SELECT count(*) FROM meter_readings WHERE meter_id = ? AND source = 'IOT'", Integer.class, meterId);
    }
}
