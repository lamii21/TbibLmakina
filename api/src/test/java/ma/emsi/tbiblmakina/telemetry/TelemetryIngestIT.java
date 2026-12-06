package ma.emsi.tbiblmakina.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.telemetry.TelemetryIngestService.Status;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Ingestion de la télémétrie : incréments, redélivrance, rejets, agrégation à la minute (ADR 0012). */
class TelemetryIngestIT extends TelemetryTestSupport {

    private User manager;
    private Machine machine;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        machine = machine(manager);
        reading(manager, machine.hours(), "1000", Instant.now().minus(2, ChronoUnit.HOURS));
    }

    @Test
    void incrementsAreAppliedOnceEvenWhenTheMessageIsRedelivered() {
        TelemetryMessage m = message(Instant.now().minus(5, ChronoUnit.MINUTES), "0.5", "41.2");
        assertThat(pipeline.handle(machine.code(), m).status()).isEqualTo(Status.ACCEPTED);
        assertThat(pipeline.handle(machine.code(), m).status()).isEqualTo(Status.DUPLICATE);

        assertThat(currentValue(machine.hours())).isEqualByComparingTo("1000.5");
        assertThat(currentValue(machine.temperature())).isEqualByComparingTo("41.2");
        // timestamptz arrondit à la microseconde.
        assertThat(jdbcTemplate.queryForObject("SELECT last_reading_at FROM meters WHERE id = ?", Instant.class,
                machine.hours())).isCloseTo(m.ts(), within(1, ChronoUnit.MICROS));
        // La valeur courante avance sans relevé persisté : un par minute seulement.
        assertThat(iotReadings(machine.hours())).isZero();
    }

    @Test
    void invalidMessagesAreRejectedWithoutSideEffects() {
        Instant now = Instant.now();
        assertThat(send(machine, now, "-0.1", null).status()).isEqualTo(Status.REJECTED);
        assertThat(send(machine, now.plus(10, ChronoUnit.MINUTES), "0.1", null).status()).isEqualTo(Status.REJECTED);
        assertThat(pipeline.handle(machine.code(), new TelemetryMessage(null, now, true, null, null, null)).status())
                .isEqualTo(Status.REJECTED);
        assertThat(pipeline.handle("NO-SUCH-MACHINE", message(now, "0.1", null)).status())
                .isEqualTo(Status.UNKNOWN_EQUIPMENT);
        assertThat(currentValue(machine.hours())).isEqualByComparingTo("1000");
    }

    @Test
    void theTopicMayCarryTheQrTokenInsteadOfTheCode() {
        String qrToken = jdbcTemplate.queryForObject("SELECT qr_token FROM equipment WHERE id = ?", String.class,
                machine.equipmentId());
        assertThat(pipeline.handle(qrToken, message(Instant.now(), "1", null)).status()).isEqualTo(Status.ACCEPTED);
        assertThat(currentValue(machine.hours())).isEqualByComparingTo("1001");
    }

    @Test
    void oneReadingPerMinuteAndPerMeterLastValueForTheCounterAverageAndMaxForTheGauge() {
        Instant minute = Instant.now().minus(10, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        String[] temperatures = {"40", "41", "42", "43", "44", "45", "46", "47", "48", "49", "50", "51"};
        for (int i = 0; i < 12; i++) { // un message toutes les 5 s, 0,00139 h chacun
            send(machine, minute.plusSeconds(5L * i), "0.00139", temperatures[i]);
        }
        assertThat(iotReadings(machine.hours())).isZero();

        send(machine, minute.plusSeconds(60), "0.00139", "60"); // ferme la minute
        assertThat(iotReadings(machine.hours())).isEqualTo(1);
        assertThat(iotReadings(machine.temperature())).isEqualTo(1);
        Map<String, Object> gauge = jdbcTemplate.queryForMap(
                "SELECT value, max_value, read_at FROM meter_readings WHERE meter_id = ? AND source = 'IOT'",
                machine.temperature());
        assertThat((BigDecimal) gauge.get("value")).isEqualByComparingTo("45.5");
        assertThat((BigDecimal) gauge.get("max_value")).isEqualByComparingTo("51");
        // 12 × 0,00139 = 0,01668 : le reliquat sous le millième n'est pas perdu.
        assertThat(jdbcTemplate.queryForObject(
                "SELECT value FROM meter_readings WHERE meter_id = ? AND source = 'IOT'", BigDecimal.class,
                machine.hours())).isEqualByComparingTo("1000.016");
        assertThat(currentValue(machine.hours())).isEqualByComparingTo("1000.018"); // 13 × 0,00139 = 0,01807

        assertThat(pipeline.flushAll()).isGreaterThanOrEqualTo(2);
        assertThat(iotReadings(machine.hours())).isEqualTo(2);
    }

    @Test
    void aManualReadingCannotGoBelowTheValueAdvancedByTelemetry() throws Exception {
        send(machine, Instant.now().minus(1, ChronoUnit.MINUTES), "30", null);
        mvc.perform(post("/api/meters/" + machine.hours() + "/readings").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("value", new BigDecimal("1010"), "readAt", Instant.now()))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("METER_READING_DECREASING"));
        reading(manager, machine.hours(), "1031", Instant.now());
    }

    @Test
    void telemetrySettingsAreValidated() throws Exception {
        telemetry(manager, machine.hours(), "runHours", null, new BigDecimal("10")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("alertHigh"));
        telemetry(manager, machine.temperature(), "temperature", new BigDecimal("90"), new BigDecimal("80"))
                .andExpect(status().isBadRequest());
        telemetry(manager, machine.temperature(), "runHours", null, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODE_ALREADY_USED"));
        telemetry(manager, machine.temperature(), "1nvalid", null, null).andExpect(status().isBadRequest());
        telemetry(createUser(RoleCode.TECHNICIAN), machine.temperature(), "temperature", null, null)
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/meters/" + machine.temperature()).header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.telemetryKey").value("temperature"))
                .andExpect(jsonPath("$.alertHigh").value(80.0));
    }

    @Test
    void theSeriesAggregatesReadingsByBucket() throws Exception {
        Instant minute = Instant.now().minus(30, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        for (int m = 0; m < 4; m++) {
            send(machine, minute.plus(m, ChronoUnit.MINUTES), "0.1", String.valueOf(40 + m));
        }
        pipeline.flushAll();

        JsonNode series = json(mvc.perform(get("/api/meters/" + machine.temperature() + "/readings/series")
                        .param("from", minute.minus(1, ChronoUnit.HOURS).toString())
                        .param("to", Instant.now().plusSeconds(60).toString())
                        .header("Authorization", bearer(createUser(RoleCode.TECHNICIAN))))
                .andExpect(status().isOk()).andReturn());
        assertThat(series.get("bucketMinutes").asInt()).isEqualTo(1);
        assertThat(series.get("points")).hasSize(4);
        assertThat(series.get("points").get(3).get("value").decimalValue()).isEqualByComparingTo("43");

        JsonNode hourly = json(mvc.perform(get("/api/meters/" + machine.hours() + "/readings/series")
                        .param("from", minute.minus(3, ChronoUnit.HOURS).toString())
                        .param("bucketMinutes", "1440").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andReturn());
        // Compteur : dernière valeur du pas.
        JsonNode last = hourly.get("points").get(hourly.get("points").size() - 1);
        assertThat(last.get("value").decimalValue()).isEqualByComparingTo("1000.4");

        mvc.perform(get("/api/meters/" + machine.hours() + "/readings/series").param("bucketMinutes", "0")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isBadRequest());
    }
}
