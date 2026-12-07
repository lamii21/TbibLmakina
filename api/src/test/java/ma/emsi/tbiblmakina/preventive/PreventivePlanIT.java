package ma.emsi.tbiblmakina.preventive;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.organization.OrganizationTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** Plans préventifs et gammes : CRUD, validations, échéance, RBAC (EF-20, EF-21, EF-23, ENF-21). */
class PreventivePlanIT extends PreventiveTestSupport {

    @Autowired
    private OrganizationTime organizationTime;

    private LocalDate today;

    @BeforeEach
    void today() {
        today = organizationTime.today();
    }

    @Test
    void calendarPlanWithRoutineAndNextDueDate() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        JsonNode plan = createPlan(manager, calendarPlan(equipmentId, 14, today.minusDays(20).toString()));

        JsonNode summary = plan.get("summary");
        assertThat(summary.get("triggerType").asText()).isEqualTo("CALENDAR");
        assertThat(summary.get("taskCount").asInt()).isEqualTo(3);
        assertThat(summary.get("schedule").get("nextDueDate").asText()).isEqualTo(today.minusDays(6).toString());
        assertThat(summary.get("schedule").get("overdueDays").asLong()).isEqualTo(6);
        assertThat(summary.get("schedule").get("overdue").asBoolean()).isTrue();
        assertThat(summary.get("schedule").get("dueNow").asBoolean()).isTrue();
        assertThat(plan.get("tasks")).hasSize(3);
        assertThat(plan.get("tasks").get(1).get("type").asText()).isEqualTo("MEASURE");
        assertThat(plan.get("tasks").get(1).get("unit").asText()).isEqualTo("bar");
        assertThat(plan.get("tasks").get(2).get("position").asInt()).isEqualTo(2);

        mvc.perform(get("/api/equipment/" + equipmentId + "/preventive-plans").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(planId(plan).toString()));
        mvc.perform(get("/api/preventive-plans").param("equipmentId", equipmentId.toString()).param("overdue", "true")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/preventive-plans").param("equipmentId", equipmentId.toString()).param("overdue", "false")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void meterPlanStartsFromTheCurrentValueAndProjectsWithTheAverageRate() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID meterId = counter(manager, equipmentId);
        Instant now = Instant.now();
        reading(manager, meterId, "1000", now.minus(20, ChronoUnit.DAYS));
        reading(manager, meterId, "1400", now.minus(1, ChronoUnit.MINUTES)); // 20 h/j

        JsonNode summary = createPlan(manager, meterPlan(equipmentId, meterId, "500", null)).get("summary");
        JsonNode schedule = summary.get("schedule");
        assertThat(schedule.get("nextDueMeterValue").decimalValue()).isEqualByComparingTo("1900");
        assertThat(schedule.get("meterRatePerDay").decimalValue()).isBetween(new java.math.BigDecimal("19.9"),
                new java.math.BigDecimal("20.1"));
        assertThat(LocalDate.parse(schedule.get("projectedMeterDueDate").asText()))
                .isBetween(today.plusDays(24), today.plusDays(26));
        assertThat(schedule.get("dueNow").asBoolean()).isFalse();
        assertThat(summary.get("meter").get("unit").asText()).isEqualTo("h");
    }

    @Test
    void crossFieldValidations() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");

        Map<String, Object> noInterval = calendarPlan(equipmentId, 7, today.toString());
        noInterval.remove("intervalValue");
        postPlan(manager, noInterval).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("intervalValue"));

        UUID gauge = meter(manager, equipmentId, "Température", "GAUGE", "°C");
        postPlan(manager, meterPlan(equipmentId, gauge, "100", null)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PLAN_METER_INVALID"));

        UUID otherEquipment = equipment(manager, "B");
        UUID foreignCounter = counter(manager, otherEquipment);
        postPlan(manager, meterPlan(equipmentId, foreignCounter, "100", null))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PLAN_METER_INVALID"));

        Map<String, Object> checkWithUnit = calendarPlan(equipmentId, 7, today.toString());
        Map<String, Object> bad = task("CHECK", "Vérifier");
        bad.put("unit", "bar");
        checkWithUnit.put("tasks", List.of(bad));
        postPlan(manager, checkWithUnit).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("tasks[0].type"));

        Map<String, Object> inverted = calendarPlan(equipmentId, 7, today.toString());
        inverted.put("tasks", List.of(measure("Pression", "bar", "5", "2")));
        postPlan(manager, inverted).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("tasks[0].minValue"));

        Map<String, Object> notTechnician = calendarPlan(equipmentId, 7, today.toString());
        notTechnician.put("defaultTechnicianId", manager.getId());
        postPlan(manager, notTechnician).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_ASSIGNEE"));
    }

    @Test
    void updateReordersTheRoutineAndKeepsStepIds() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        JsonNode plan = createPlan(manager, calendarPlan(equipmentId, 7, today.toString()));
        UUID id = planId(plan);
        JsonNode tasks = plan.get("tasks");

        // Nouvel ordre : photo, check ; la mesure est retirée ; une étape est ajoutée à la fin.
        List<Map<String, Object>> reordered = new ArrayList<>();
        reordered.add(existing(tasks.get(2)));
        reordered.add(existing(tasks.get(0)));
        reordered.add(task("CHECK", "Resserrer les raccords"));
        Map<String, Object> body = calendarPlan(equipmentId, 10, today.toString());
        body.put("tasks", reordered);
        body.put("version", plan.get("summary").get("version").asLong());
        JsonNode updated = json(mvc.perform(put("/api/preventive-plans/" + id).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isOk()).andReturn());

        JsonNode newTasks = updated.get("tasks");
        assertThat(newTasks).hasSize(3);
        assertThat(newTasks.get(0).get("id").asText()).isEqualTo(tasks.get(2).get("id").asText());
        assertThat(newTasks.get(1).get("id").asText()).isEqualTo(tasks.get(0).get("id").asText());
        assertThat(newTasks.get(2).get("label").asText()).isEqualTo("Resserrer les raccords");
        assertThat(updated.get("summary").get("intervalValue").asInt()).isEqualTo(10);

        // Version périmée : 409.
        mvc.perform(put("/api/preventive-plans/" + id).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));

        // L'équipement d'un plan ne change pas.
        body.put("equipmentId", equipment(manager, "B"));
        body.put("version", updated.get("summary").get("version").asLong());
        mvc.perform(put("/api/preventive-plans/" + id).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creationIsIdempotentWithAClientId() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        Map<String, Object> body = calendarPlan(equipmentId, 7, today.toString());
        UUID clientId = UUID.randomUUID();
        body.put("id", clientId);
        createPlan(manager, body);
        JsonNode again = createPlan(manager, body);
        assertThat(planId(again)).isEqualTo(clientId);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM preventive_plans WHERE id = ?", Long.class,
                clientId)).isEqualTo(1);
    }

    @Test
    void deleteIsLogical() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID id = planId(createPlan(manager, calendarPlan(equipmentId, 7, today.toString())));
        mvc.perform(delete("/api/preventive-plans/" + id).header("Authorization", bearer(manager)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/preventive-plans/" + id).header("Authorization", bearer(manager)))
                .andExpect(status().isNotFound());
        assertThat(jdbcTemplate.queryForObject("SELECT deleted_at IS NOT NULL FROM preventive_plans WHERE id = ?",
                Boolean.class, id)).isTrue();
    }

    @Test
    void rbacForTheSixRoles() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID id = planId(createPlan(manager, calendarPlan(equipmentId, 7, today.toString())));

        for (RoleCode role : RoleCode.values()) {
            User user = createUser(role);
            boolean canRead = role != RoleCode.OPERATOR && role != RoleCode.STOREKEEPER;
            mvc.perform(get("/api/preventive-plans/" + id).header("Authorization", bearer(user)))
                    .andExpect(canRead ? status().isOk() : status().isForbidden());
            boolean canWrite = role == RoleCode.MAINTENANCE_MANAGER;
            postPlan(user, calendarPlan(equipmentId, 7, today.toString()))
                    .andExpect(canWrite ? status().isCreated() : status().isForbidden());
            mvc.perform(delete("/api/preventive-plans/" + UUID.randomUUID()).header("Authorization", bearer(user)))
                    .andExpect(canWrite ? status().isNotFound() : status().isForbidden());
        }
    }

    private static Map<String, Object> existing(JsonNode task) {
        Map<String, Object> t = new HashMap<>();
        t.put("id", task.get("id").asText());
        t.put("type", task.get("type").asText());
        t.put("label", task.get("label").asText());
        if (task.hasNonNull("unit")) {
            t.put("unit", task.get("unit").asText());
        }
        return t;
    }
}
