package ma.emsi.tbiblmakina.failurecode;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** EF-18 (codes de panne) et EI-07 (modèle de check-list de consignation) : référentiels ADMIN. */
class InterventionReferentialIT extends AbstractIntegrationTest {

    @Test
    void adminManagesFailureCodesAndEveryoneCanRead() throws Exception {
        User admin = createUser(RoleCode.ADMIN);
        User technician = createUser(RoleCode.TECHNICIAN);
        String code = "FUITE-" + UUID.randomUUID().toString().substring(0, 6);

        Map<String, Object> body = new HashMap<>();
        body.put("type", "SYMPTOM");
        body.put("code", code);
        body.put("labelFr", "Fuite d'huile");
        body.put("labelAr", "تسرب الزيت");
        body.put("equipmentFamily", "PRESS");

        mvc.perform(post("/api/failure-codes").header("Authorization", bearer(technician))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isForbidden());
        JsonNode created = json(mvc.perform(post("/api/failure-codes").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated()).andReturn());
        String id = created.get("id").asText();

        mvc.perform(post("/api/failure-codes").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODE_ALREADY_USED"));

        mvc.perform(get("/api/failure-codes?type=SYMPTOM&family=PRESS").header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", hasItem(code)));
        mvc.perform(get("/api/failure-codes?type=CAUSE").header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == '" + code + "')]").isEmpty());

        body.put("type", "CAUSE");
        body.put("version", created.get("version").asLong());
        mvc.perform(put("/api/failure-codes/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/failure-codes/" + id).header("Authorization", bearer(technician)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/failure-codes/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
    }

    @Test
    void lockoutChecklistIsAdminOnlyAndShipsWithFiveDefaultSteps() throws Exception {
        User admin = createUser(RoleCode.ADMIN);
        User manager = createUser(RoleCode.MAINTENANCE_MANAGER);

        mvc.perform(get("/api/admin/lockout-checklist").header("Authorization", bearer(manager)))
                .andExpect(status().isForbidden());
        JsonNode original = json(mvc.perform(get("/api/admin/lockout-checklist").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(5)))
                .andReturn());

        // Ajout d'une étape propre aux presses, puis restauration du modèle initial (base partagée).
        List<Map<String, Object>> items = new ArrayList<>();
        original.forEach(item -> items.add(itemOf(item)));
        Map<String, Object> extra = new HashMap<>();
        extra.put("labelFr", "Caler le coulisseau");
        extra.put("equipmentFamily", "PRESS");
        items.add(extra);
        mvc.perform(put("/api/admin/lockout-checklist").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("items", items))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(original.size() + 1))
                .andExpect(jsonPath("$[" + original.size() + "].position").value(original.size()))
                .andExpect(jsonPath("$[" + original.size() + "].equipmentFamily").value("PRESS"));

        List<Map<String, Object>> restored = new ArrayList<>();
        original.forEach(item -> restored.add(itemOf(item)));
        mvc.perform(put("/api/admin/lockout-checklist").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("items", restored))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(original.size()));
    }

    private static Map<String, Object> itemOf(JsonNode item) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", item.get("id").asText());
        map.put("labelFr", item.get("labelFr").asText());
        map.put("labelAr", item.get("labelAr").isNull() ? null : item.get("labelAr").asText());
        map.put("equipmentFamily", item.get("equipmentFamily").isNull() ? null : item.get("equipmentFamily").asText());
        map.put("active", item.get("active").asBoolean());
        return map;
    }
}
