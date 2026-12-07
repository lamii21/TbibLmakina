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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Alertes de seuil : déduplication, cycle de vie, hystérésis, DI, droits des 6 rôles (ADR 0011). */
class AlertIT extends TelemetryTestSupport {

    private User manager;
    private Machine machine;
    private Instant t0;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        machine = machine(manager);
        t0 = Instant.now().minus(20, ChronoUnit.MINUTES);
    }

    @Test
    void aBreachRaisesOneAlertUpdatedWhileTheTemperatureStaysHigh() throws Exception {
        send(machine, t0, null, "75");
        assertThat(alerts()).isEmpty();

        send(machine, t0.plusSeconds(5), null, "82.5");
        send(machine, t0.plusSeconds(10), null, "91");
        send(machine, t0.plusSeconds(15), null, "86");

        List<Map<String, Object>> rows = alerts();
        assertThat(rows).hasSize(1);
        UUID alertId = (UUID) rows.get(0).get("id");
        JsonNode alert = alert(manager, alertId);
        assertThat(alert.get("status").asText()).isEqualTo("NEW");
        assertThat(alert.get("type").asText()).isEqualTo("THRESHOLD_HIGH");
        assertThat(alert.get("triggerValue").decimalValue()).isEqualByComparingTo("82.5");
        assertThat(alert.get("peakValue").decimalValue()).isEqualByComparingTo("91");
        assertThat(alert.get("lastValue").decimalValue()).isEqualByComparingTo("86");
        assertThat(alert.get("threshold").decimalValue()).isEqualByComparingTo("80");
        assertThat(alert.get("equipment").get("code").asText()).isEqualTo(machine.code());
        assertThat(alert.get("meter").get("unit").asText()).isEqualTo("°C");

        // Relevé immédiat au déclenchement, protégé de la purge.
        UUID raisedReading = (UUID) rows.get(0).get("raised_reading_id");
        assertThat(jdbcTemplate.queryForObject("SELECT value FROM meter_readings WHERE id = ?", BigDecimal.class,
                raisedReading)).isEqualByComparingTo("82.5");
        // Notification aux responsables du site (le responsable de test couvre tous les sites).
        assertThat(jdbcTemplate.queryForObject("""
                SELECT count(*) FROM notifications WHERE recipient_id = ? AND type = 'ALERT_RAISED' AND entity_id = ?
                """, Integer.class, manager.getId(), alertId)).isEqualTo(1);

        mvc.perform(get("/api/alerts").param("equipmentId", machine.equipmentId().toString())
                        .param("status", "NEW", "ACKNOWLEDGED").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(alertId.toString()));
        mvc.perform(get("/api/alerts/summary").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newCount").isNumber());
    }

    @Test
    void aNewAlertStaysUntilAcknowledgedAndIsThenResolvedAtOnceIfTheValueIsBack() throws Exception {
        send(machine, t0, null, "85");
        send(machine, t0.plusSeconds(5), null, "60");
        UUID alertId = alertId();
        assertThat(alert(manager, alertId).get("status").asText()).isEqualTo("NEW");

        acknowledge(manager, alertId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.acknowledgedBy.id").value(manager.getId().toString()));
        acknowledge(manager, alertId).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ALERT_STATUS"));

        // Nouveau dépassement : nouvelle alerte.
        send(machine, t0.plusSeconds(10), null, "88");
        assertThat(alerts()).hasSize(2);
    }

    @Test
    void anAcknowledgedAlertIsResolvedWhenTheValueComesBackBeyondTheHysteresis() throws Exception {
        send(machine, t0, null, "85");
        UUID alertId = alertId();
        acknowledge(manager, alertId).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));

        send(machine, t0.plusSeconds(5), null, "79"); // sous le seuil mais dans l'hystérésis (2)
        assertThat(alert(manager, alertId).get("status").asText()).isEqualTo("ACKNOWLEDGED");
        send(machine, t0.plusSeconds(10), null, "77.5");
        JsonNode resolved = alert(manager, alertId);
        assertThat(resolved.get("status").asText()).isEqualTo("RESOLVED");
        assertThat(resolved.get("lastValue").decimalValue()).isEqualByComparingTo("77.5");
        UUID resolvedReading = jdbcTemplate.queryForObject("SELECT resolved_reading_id FROM alerts WHERE id = ?",
                UUID.class, alertId);
        assertThat(jdbcTemplate.queryForObject("SELECT value FROM meter_readings WHERE id = ?", BigDecimal.class,
                resolvedReading)).isEqualByComparingTo("77.5");
    }

    @Test
    void aLowThresholdWorksTheSameWay() throws Exception {
        telemetry(manager, machine.temperature(), "temperature", new BigDecimal("5"), new BigDecimal("80"))
                .andExpect(status().isOk());
        send(machine, t0, null, "3");
        List<Map<String, Object>> rows = alerts();
        assertThat(rows).singleElement().satisfies(r -> assertThat(r.get("type")).isEqualTo("THRESHOLD_LOW"));
    }

    @Test
    void aWorkRequestIsCreatedOnceFromAnAlertWithTheIotSource() throws Exception {
        send(machine, t0, null, "95");
        UUID alertId = alertId();
        User technician = createUser(RoleCode.TECHNICIAN);

        JsonNode request = json(workRequest(technician, alertId, Map.of("equipmentStopped", true))
                .andExpect(status().isCreated()).andReturn());
        assertThat(request.get("source").asText()).isEqualTo("IOT");
        assertThat(request.get("description").asText()).contains("95").contains("> 80").contains("°C");
        assertThat(Instant.parse(request.get("observedAt").asText())).isCloseTo(t0, within(1, ChronoUnit.MICROS));
        assertThat(alert(manager, alertId).get("workRequest").get("number").asText())
                .isEqualTo(request.get("number").asText());

        workRequest(manager, alertId, Map.of("equipmentStopped", false)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALERT_ALREADY_HAS_WORK_REQUEST"));
    }

    @Test
    void permissionsAreThoseOfTheWorkRequests() throws Exception {
        send(machine, t0, null, "95");
        UUID alertId = alertId();

        for (RoleCode role : List.of(RoleCode.MAINTENANCE_MANAGER, RoleCode.TECHNICIAN, RoleCode.MANAGEMENT,
                RoleCode.ADMIN)) {
            mvc.perform(get("/api/alerts/" + alertId).header("Authorization", bearer(createUser(role))))
                    .andExpect(status().isOk());
        }
        for (RoleCode role : List.of(RoleCode.OPERATOR, RoleCode.STOREKEEPER)) {
            mvc.perform(get("/api/alerts").header("Authorization", bearer(createUser(role))))
                    .andExpect(status().isForbidden());
        }
        // Prise en compte : responsable seulement.
        for (RoleCode role : List.of(RoleCode.TECHNICIAN, RoleCode.MANAGEMENT, RoleCode.ADMIN, RoleCode.OPERATOR,
                RoleCode.STOREKEEPER)) {
            acknowledge(createUser(role), alertId).andExpect(status().isForbidden());
        }
        // DI : technicien et responsable ; l'opérateur (qui ne voit pas les alertes), la direction,
        // le magasinier et l'admin non.
        for (RoleCode role : List.of(RoleCode.OPERATOR, RoleCode.MANAGEMENT, RoleCode.STOREKEEPER, RoleCode.ADMIN)) {
            workRequest(createUser(role), alertId, Map.of("equipmentStopped", false)).andExpect(status().isForbidden());
        }
        acknowledge(createUser(RoleCode.MAINTENANCE_MANAGER), alertId).andExpect(status().isOk());
    }

    private List<Map<String, Object>> alerts() {
        return jdbcTemplate.queryForList(
                "SELECT id, type, status, raised_reading_id FROM alerts WHERE meter_id = ? ORDER BY raised_at",
                machine.temperature());
    }

    private UUID alertId() {
        List<Map<String, Object>> rows = alerts();
        assertThat(rows).hasSize(1);
        return (UUID) rows.get(0).get("id");
    }

    private JsonNode alert(User user, UUID alertId) throws Exception {
        return json(mvc.perform(get("/api/alerts/" + alertId).header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn());
    }

    private ResultActions acknowledge(User user, UUID alertId) throws Exception {
        return mvc.perform(post("/api/alerts/" + alertId + "/acknowledge").header("Authorization", bearer(user)));
    }

    private ResultActions workRequest(User user, UUID alertId, Map<String, Object> body) throws Exception {
        return mvc.perform(post("/api/alerts/" + alertId + "/work-request").header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }
}
