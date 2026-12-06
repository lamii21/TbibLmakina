package ma.emsi.tbiblmakina.preventive;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.organization.OrganizationTime;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/** Charge prévisionnelle du préventif sur 3 mois (EF-24). */
class ForecastIT extends PreventiveTestSupport {

    @Autowired
    private OrganizationTime organizationTime;

    @Autowired
    private PreventiveGenerator generator;

    private LocalDate today;
    private User manager;

    @BeforeEach
    void setUp() {
        today = organizationTime.today();
        manager = manager();
    }

    @Test
    void calendarOccurrencesOverThreeMonthsWithTheOverdueOneToday() throws Exception {
        UUID equipmentId = equipment(manager, "B");
        createPlan(manager, calendarPlan(equipmentId, 14, today.minusDays(20).toString()));

        JsonNode forecast = forecast(manager, equipmentId, today, today.plusDays(90));
        List<String> dates = dates(forecast);
        assertThat(dates).containsExactly(today.toString(), today.plusDays(14).toString(),
                today.plusDays(28).toString(), today.plusDays(42).toString(), today.plusDays(56).toString(),
                today.plusDays(70).toString(), today.plusDays(84).toString());
        assertThat(forecast.get("items").get(0).get("overdue").asBoolean()).isTrue();
        assertThat(forecast.get("items").get(1).get("overdue").asBoolean()).isFalse();
        assertThat(forecast.get("items").get(0).get("reason").asText()).isEqualTo("CALENDAR");
        assertThat(forecast.get("items").get(0).get("equipment").get("id").asText()).isEqualTo(equipmentId.toString());
        assertThat(forecast.get("days")).hasSize(7);
        assertThat(forecast.get("days").get(0).get("plannedMinutes").asLong()).isEqualTo(45);
        assertThat(forecast.get("zone").asText()).isEqualTo(organizationTime.zone().getId());
    }

    @Test
    void anOpenWorkOrderReplacesTheFirstOccurrence() throws Exception {
        UUID equipmentId = equipment(manager, "B");
        UUID planId = planId(createPlan(manager, calendarPlan(equipmentId, 14, today.minusDays(14).toString())));
        String number = generator.generateNow(planId).workOrder().number();

        JsonNode forecast = forecast(manager, equipmentId, today, today.plusDays(30));
        assertThat(dates(forecast)).containsExactly(today.toString(), today.plusDays(14).toString(),
                today.plusDays(28).toString());
        JsonNode first = forecast.get("items").get(0);
        assertThat(first.get("workOrder").get("number").asText()).isEqualTo(number);
        assertThat(first.get("workOrder").get("status").asText()).isIn("NEW", "PLANNED");
        assertThat(forecast.get("items").get(1).get("workOrder").isNull()).isTrue();
    }

    @Test
    void meterOccurrencesAreProjectedWithTheAverageRate() throws Exception {
        UUID equipmentId = equipment(manager, "B");
        UUID meterId = counter(manager, equipmentId);
        Instant now = Instant.now();
        reading(manager, meterId, "1000", now.minus(20, ChronoUnit.DAYS));
        reading(manager, meterId, "1400", now.minus(1, ChronoUnit.MINUTES)); // 20 h/j
        createPlan(manager, meterPlan(equipmentId, meterId, "500", null));

        JsonNode forecast = forecast(manager, equipmentId, today, today.plusDays(90));
        List<String> dates = dates(forecast);
        assertThat(dates).hasSize(3); // 1900, 2400, 2900 h : tous les 25 jours environ
        assertThat(LocalDate.parse(dates.get(0))).isBetween(today.plusDays(24), today.plusDays(26));
        assertThat(LocalDate.parse(dates.get(2))).isBetween(today.plusDays(74), today.plusDays(78));
        forecast.get("items").forEach(i -> assertThat(i.get("reason").asText()).isEqualTo("METER"));
        assertThat(forecast.get("days").get(0).get("plannedMinutes").asLong()).isEqualTo(90);
    }

    @Test
    void siteFilterHorizonLimitAndPermissions() throws Exception {
        UUID equipmentId = equipment(manager, "B");
        createPlan(manager, calendarPlan(equipmentId, 7, today.toString()));

        JsonNode otherSite = json(mvc.perform(get("/api/preventive/forecast")
                        .param("equipmentId", equipmentId.toString()).param("siteId", UUID.randomUUID().toString())
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andReturn());
        assertThat(otherSite.get("items")).isEmpty();

        call(manager, equipmentId, today, today.plusDays(93)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        call(manager, equipmentId, today, today.minusDays(1)).andExpect(status().isBadRequest());
        // Défaut : 3 mois à partir d'aujourd'hui.
        mvc.perform(get("/api/preventive/forecast").param("equipmentId", equipmentId.toString())
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value(today.toString()))
                .andExpect(jsonPath("$.to").value(today.plusMonths(3).toString()));

        call(createUser(RoleCode.TECHNICIAN), equipmentId, today, today.plusDays(30)).andExpect(status().isOk());
        call(createUser(RoleCode.OPERATOR), equipmentId, today, today.plusDays(30)).andExpect(status().isForbidden());
    }

    private JsonNode forecast(User user, UUID equipmentId, LocalDate from, LocalDate to) throws Exception {
        return json(call(user, equipmentId, from, to).andExpect(status().isOk()).andReturn());
    }

    private ResultActions call(User user, UUID equipmentId, LocalDate from, LocalDate to) throws Exception {
        return mvc.perform(get("/api/preventive/forecast").param("equipmentId", equipmentId.toString())
                .param("from", from.toString()).param("to", to.toString()).header("Authorization", bearer(user)));
    }

    private static List<String> dates(JsonNode forecast) {
        List<String> dates = new ArrayList<>();
        forecast.get("items").forEach(i -> dates.add(i.get("date").asText()));
        return dates;
    }
}
