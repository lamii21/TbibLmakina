package ma.emsi.tbiblmakina.equipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** EF-01, EF-02, EF-04, EF-05, EF-07 : API Équipements de bout en bout, sur PostgreSQL. */
class EquipmentIT extends EquipmentTestSupport {

    @Test
    void createReadAndUpdateWithOptimisticLocking() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        UUID clientId = UuidV7.generate();
        Map<String, Object> body = equipmentBody(plant.line1().getId(), null, uniqueCode("prs").toLowerCase());
        body.put("id", clientId);
        body.put("productionValuePerHour", 4200.5);
        body.put("commissioningDate", "2019-03-15");

        mvc.perform(post("/api/equipment").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/equipment/" + clientId)))
                .andExpect(jsonPath("$.id").value(clientId.toString()))
                .andExpect(jsonPath("$.code").value(((String) body.get("code")).toUpperCase()))
                .andExpect(jsonPath("$.site.code").value(plant.site().getCode()))
                .andExpect(jsonPath("$.workshop.id").value(plant.workshop().getId().toString()))
                .andExpect(jsonPath("$.area.id").value(plant.line1().getId().toString()))
                .andExpect(jsonPath("$.qrUrl", startsWith("http://localhost:3000/q/")))
                .andExpect(jsonPath("$.version").value(0));

        body.put("status", "DOWN");
        body.put("version", 0);
        mvc.perform(put("/api/equipment/" + clientId).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.version").value(1));

        // Même version périmée : refusée.
        mvc.perform(put("/api/equipment/" + clientId).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));

        // Code déjà utilisé (insensible à la casse).
        Map<String, Object> duplicate = equipmentBody(plant.line2().getId(), null, (String) body.get("code"));
        mvc.perform(post("/api/equipment").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODE_ALREADY_USED"));
    }

    @Test
    void validationErrorsListTheInvalidFields() throws Exception {
        mvc.perform(post("/api/equipment").header("Authorization", bearer(manager()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("code", "bad code!", "criticality", "A"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[?(@.field == 'areaId')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'code')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'family')]").exists());
    }

    @Test
    void treeNestsSubAssembliesWithoutDepthLimit() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        String pressCode = uniqueCode("PRS");
        UUID press = createEquipment(manager, plant.line1().getId(), null, pressCode);
        UUID hydraulic = createEquipment(manager, plant.line1().getId(), press, pressCode + "-HYD");
        UUID pump = createEquipment(manager, plant.line1().getId(), hydraulic, pressCode + "-HYD-P");
        createEquipment(manager, plant.line1().getId(), pump, pressCode + "-HYD-P-M");

        JsonNode tree = json(mvc.perform(get("/api/equipment/tree").param("siteId", plant.site().getId().toString())
                        .header("Authorization", bearer(createUser(ma.emsi.tbiblmakina.security.RoleCode.OPERATOR))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andReturn());

        JsonNode site = tree.get(0);
        assertThat(site.get("type").asText()).isEqualTo("SITE");
        JsonNode workshop = site.get("children").get(0);
        assertThat(workshop.get("type").asText()).isEqualTo("WORKSHOP");
        JsonNode line1 = workshop.get("children").get(0);
        assertThat(line1.get("type").asText()).isEqualTo("LINE");
        JsonNode node = line1.get("children").get(0);
        for (String suffix : List.of("", "-HYD", "-HYD-P", "-HYD-P-M")) {
            assertThat(node.get("code").asText()).isEqualTo(pressCode + suffix);
            assertThat(node.get("status").asText()).isEqualTo("RUNNING");
            node = node.get("children").get(0);
        }
    }

    @Test
    void searchCombinesFiltersAndAWorkshopIncludesItsLines() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        String tag = UUID.randomUUID().toString().substring(0, 6);
        Map<String, Object> a = equipmentBody(plant.line1().getId(), null, uniqueCode("CMP"));
        a.put("name", "Compresseur " + tag);
        a.put("criticality", "A");
        createEquipment(manager, a);
        Map<String, Object> b = equipmentBody(plant.line2().getId(), null, uniqueCode("CNV"));
        b.put("name", "Convoyeur " + tag);
        b.put("criticality", "C");
        b.put("status", "DOWN");
        createEquipment(manager, b);

        String token = bearer(manager);
        mvc.perform(get("/api/equipment").param("areaId", plant.workshop().getId().toString())
                        .header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/equipment").param("siteId", plant.site().getId().toString())
                        .param("criticality", "C").param("status", "DOWN").header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Convoyeur " + tag));
        mvc.perform(get("/api/equipment").param("q", "compresseur " + tag.toUpperCase())
                        .header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/equipment").param("areaId", plant.line2().getId().toString())
                        .param("sort", "name,desc").header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.sort[0]").value("name,desc"));
        mvc.perform(get("/api/equipment").param("sort", "qrToken,asc").header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SORT_PROPERTY"));
    }

    @Test
    void hierarchyRulesAreEnforced() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        String code = uniqueCode("PRS");
        UUID press = createEquipment(manager, plant.line1().getId(), null, code);
        UUID hydraulic = createEquipment(manager, plant.line1().getId(), press, code + "-HYD");

        // Un sous-ensemble est dans la même ligne que son parent.
        mvc.perform(post("/api/equipment").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(equipmentBody(plant.line2().getId(), press, code + "-X"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_HIERARCHY"));

        // Pas de cycle : la presse ne peut pas devenir l'enfant de son propre sous-ensemble.
        Map<String, Object> cycle = equipmentBody(plant.line1().getId(), hydraulic, code);
        cycle.put("version", 0);
        mvc.perform(put("/api/equipment/" + press).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(cycle)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_HIERARCHY"));
    }

    @Test
    void movingAMachineMovesItsSubAssembliesAndDeleteRespectsTheTree() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        String code = uniqueCode("PRS");
        UUID press = createEquipment(manager, plant.line1().getId(), null, code);
        UUID hydraulic = createEquipment(manager, plant.line1().getId(), press, code + "-HYD");
        UUID pump = createEquipment(manager, plant.line1().getId(), hydraulic, code + "-HYD-P");

        Map<String, Object> move = equipmentBody(plant.line2().getId(), null, code);
        move.put("version", 0);
        mvc.perform(put("/api/equipment/" + press).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(move)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.area.id").value(plant.line2().getId().toString()));
        mvc.perform(get("/api/equipment/" + pump).header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.area.id").value(plant.line2().getId().toString()));

        mvc.perform(delete("/api/equipment/" + press).header("Authorization", bearer(manager)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESOURCE_IN_USE"));
        mvc.perform(delete("/api/equipment/" + pump).header("Authorization", bearer(manager)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/equipment/" + pump).header("Authorization", bearer(manager)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/equipment").param("parentId", hydraulic.toString())
                        .header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void qrCodeLabelsAndScanResolution() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        UUID first = createEquipment(manager, plant.line1().getId(), null, uniqueCode("PRS"));
        UUID second = createEquipment(manager, plant.line1().getId(), null, uniqueCode("PRS"));

        byte[] png = mvc.perform(get("/api/equipment/" + first + "/qr.png").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(png).startsWith(0x89, 'P', 'N', 'G');

        byte[] pdf = mvc.perform(post("/api/equipment/labels").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("ids", List.of(first, second), "startPosition", 4))))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        mvc.perform(post("/api/equipment/labels").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("ids", List.of(UUID.randomUUID())))))
                .andExpect(status().isNotFound());

        String token = json(mvc.perform(get("/api/equipment/" + first).header("Authorization", bearer(manager)))
                .andReturn()).get("qrToken").asText();
        mvc.perform(get("/api/equipment/by-qr/" + token).header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(first.toString()));
    }

    @Test
    void historyIsEmptyForANewEquipment() throws Exception {
        User manager = manager();
        UUID press = createEquipment(manager, createPlant().line1().getId(), null, uniqueCode("PRS"));

        mvc.perform(get("/api/equipment/" + press + "/history").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events", hasSize(0)))
                .andExpect(jsonPath("$.totals.workOrders").value(0))
                .andExpect(jsonPath("$.totals.totalCost").value(0.0));
    }

    @Test
    void suppliersAreListedForTheEquipmentForm() throws Exception {
        mvc.perform(get("/api/suppliers").header("Authorization", bearer(manager())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
}
