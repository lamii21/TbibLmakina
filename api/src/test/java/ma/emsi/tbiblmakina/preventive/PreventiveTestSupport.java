package ma.emsi.tbiblmakina.preventive;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.user.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** Fixtures des tests d'intégration du module préventif (phase 4). */
public abstract class PreventiveTestSupport extends InterventionTestSupport {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected UUID meter(User manager, UUID equipmentId, String name, String kind, String unit) throws Exception {
        Map<String, Object> body = Map.of("name", name, "kind", kind, "unit", unit);
        return UUID.fromString(json(mvc.perform(post("/api/equipment/" + equipmentId + "/meters")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(body)))
                .andExpect(status().isCreated()).andReturn()).get("id").asText());
    }

    protected UUID counter(User manager, UUID equipmentId) throws Exception {
        return meter(manager, equipmentId, "Heures de marche", "COUNTER", "h");
    }

    protected void reading(User user, UUID meterId, String value, Instant readAt) throws Exception {
        mvc.perform(post("/api/meters/" + meterId + "/readings").header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("value", new BigDecimal(value), "readAt", readAt))))
                .andExpect(status().isCreated());
    }

    protected static Map<String, Object> task(String type, String label) {
        Map<String, Object> t = new HashMap<>();
        t.put("type", type);
        t.put("label", label);
        return t;
    }

    protected static Map<String, Object> measure(String label, String unit, String min, String max) {
        Map<String, Object> t = task("MEASURE", label);
        t.put("unit", unit);
        t.put("minValue", min == null ? null : new BigDecimal(min));
        t.put("maxValue", max == null ? null : new BigDecimal(max));
        return t;
    }

    protected static List<Map<String, Object>> routine() {
        return new ArrayList<>(List.of(task("CHECK", "Purger le condensat"),
                measure("Pression d'huile", "bar", "2", "4"), task("PHOTO", "Photo du filtre remplacé")));
    }

    /** Plan par calendrier dont la référence de départ est {@code startDate}. */
    protected Map<String, Object> calendarPlan(UUID equipmentId, int days, String startDate) {
        Map<String, Object> body = new HashMap<>();
        body.put("equipmentId", equipmentId);
        body.put("name", "Graissage " + UUID.randomUUID().toString().substring(0, 6));
        body.put("triggerType", "CALENDAR");
        body.put("intervalValue", days);
        body.put("intervalUnit", "DAY");
        body.put("leadTimeDays", 0);
        body.put("priority", "HIGH");
        body.put("estimatedMinutes", 45);
        body.put("startDate", startDate);
        body.put("tasks", routine());
        return body;
    }

    protected Map<String, Object> meterPlan(UUID equipmentId, UUID meterId, String interval, String startValue) {
        Map<String, Object> body = new HashMap<>();
        body.put("equipmentId", equipmentId);
        body.put("name", "Vidange " + UUID.randomUUID().toString().substring(0, 6));
        body.put("triggerType", "METER");
        body.put("meterId", meterId);
        body.put("meterInterval", new BigDecimal(interval));
        body.put("meterStartValue", startValue == null ? null : new BigDecimal(startValue));
        body.put("estimatedMinutes", 90);
        body.put("tasks", routine());
        return body;
    }

    protected ResultActions postPlan(User user, Map<String, Object> body) throws Exception {
        return mvc.perform(post("/api/preventive-plans").header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    protected JsonNode createPlan(User manager, Map<String, Object> body) throws Exception {
        return json(postPlan(manager, body).andExpect(status().isCreated()).andReturn());
    }

    protected UUID planId(JsonNode plan) {
        return UUID.fromString(plan.get("summary").get("id").asText());
    }

    protected JsonNode plan(User user, UUID id) throws Exception {
        return json(mvc.perform(get("/api/preventive-plans/" + id).header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn());
    }

    /** OT préventifs (tous statuts) d'un plan. */
    protected List<UUID> workOrdersOfPlan(UUID planId) {
        return jdbcTemplate.queryForList("SELECT id FROM work_orders WHERE preventive_plan_id = ? AND deleted_at IS NULL",
                UUID.class, planId);
    }
}
