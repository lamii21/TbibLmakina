package ma.emsi.tbiblmakina.stock;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** EF-30 : catalogue, fournisseurs avec délai et prix, équipements compatibles, droits §3.1. */
class PartCatalogIT extends StockTestSupport {

    @Test
    void storekeeperCreatesAPartWhoseQuantitiesComeOnlyFromMovements() throws Exception {
        User storekeeper = storekeeper();
        Map<String, Object> body = partBody(uniqueCode("SKF"), "4");
        body.put("quantityOnHand", 999); // ignoré : pas un champ du contrat
        mvc.perform(post("/api/parts").header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityOnHand").value(0))
                .andExpect(jsonPath("$.quantityAvailable").value(0))
                .andExpect(jsonPath("$.averageUnitCost").value(0))
                .andExpect(jsonPath("$.belowMinimum").value(true))
                .andExpect(jsonPath("$.warehouse").value("MAG-IT"));

        mvc.perform(post("/api/parts").header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODE_ALREADY_USED"));
    }

    @Test
    void catalogueIsReadByEveryRoleButTheOperatorAndWrittenByTheStorekeeperOnly() throws Exception {
        User storekeeper = storekeeper();
        UUID part = part(storekeeper, "2");
        for (RoleCode reader : new RoleCode[] {RoleCode.MAINTENANCE_MANAGER, RoleCode.TECHNICIAN, RoleCode.MANAGEMENT,
                RoleCode.ADMIN}) {
            mvc.perform(get("/api/parts/" + part).header("Authorization", bearer(createUser(reader))))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/parts").header("Authorization", bearer(createUser(reader)))
                            .contentType(MediaType.APPLICATION_JSON).content(toJson(partBody(uniqueCode("X"), "1"))))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/parts").header("Authorization", bearer(createUser(RoleCode.OPERATOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    void filtersByCategoryWarehouseAndBelowMinimum() throws Exception {
        User storekeeper = storekeeper();
        String warehouse = uniqueCode("MAG");
        Map<String, Object> below = partBody(uniqueCode("F"), "3");
        below.put("warehouse", warehouse);
        below.put("category", "FILTER");
        Map<String, Object> noThreshold = partBody(uniqueCode("F"), "0");
        noThreshold.put("warehouse", warehouse);
        noThreshold.put("category", "FILTER");
        for (Map<String, Object> b : new Map[] {below, noThreshold}) {
            mvc.perform(post("/api/parts").header("Authorization", bearer(storekeeper))
                    .contentType(MediaType.APPLICATION_JSON).content(toJson(b))).andExpect(status().isCreated());
        }
        mvc.perform(get("/api/parts").param("warehouse", warehouse).param("category", "FILTER")
                        .param("belowMinimum", "true").header("Authorization", bearer(storekeeper)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].reference").value(below.get("reference")));
        mvc.perform(get("/api/parts/warehouses").header("Authorization", bearer(storekeeper)))
                .andExpect(jsonPath("$", hasItem(warehouse)));
        mvc.perform(get("/api/parts").param("sort", "secret,asc").header("Authorization", bearer(storekeeper)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SORT_PROPERTY"));
    }

    @Test
    void suppliersCarryPriceAndLeadTimeWithTheSupplierDelayAsFallback() throws Exception {
        User storekeeper = storekeeper();
        UUID part = part(storekeeper, "2");
        Map<String, Object> supplierBody = new HashMap<>();
        supplierBody.put("name", "Roulements IT " + UUID.randomUUID());
        supplierBody.put("leadTimeDays", 9);
        UUID supplier = UUID.fromString(json(mvc.perform(post("/api/suppliers")
                        .header("Authorization", bearer(storekeeper)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(supplierBody)))
                .andExpect(status().isCreated()).andReturn()).get("id").asText());
        mvc.perform(post("/api/suppliers").header("Authorization", bearer(manager()))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(supplierBody)))
                .andExpect(status().isForbidden());

        Map<String, Object> link = new HashMap<>();
        link.put("supplierReference", "6205-2RS");
        link.put("unitPrice", 42.5);
        mvc.perform(put("/api/parts/" + part + "/suppliers/" + supplier).header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(link)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].leadTimeDays").value(9))
                .andExpect(jsonPath("$[0].unitPrice").value(42.5));
        link.put("leadTimeDays", 3);
        mvc.perform(put("/api/parts/" + part + "/suppliers/" + supplier).header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(link)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].leadTimeDays").value(3));
    }

    @Test
    void compatibleEquipmentIsVisibleFromBothSides() throws Exception {
        User storekeeper = storekeeper();
        User manager = manager();
        UUID part = part(storekeeper, "2");
        UUID equipment = equipment(manager, "B");
        mvc.perform(put("/api/parts/" + part + "/equipment/" + equipment).header("Authorization", bearer(storekeeper)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/equipment/" + equipment + "/parts").header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$[0].id").value(part.toString()))
                .andExpect(jsonPath("$[0].belowMinimum").value(true));
        mvc.perform(get("/api/parts").param("equipmentId", equipment.toString())
                        .header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void emptyPartIsSoftDeleted() throws Exception {
        User storekeeper = storekeeper();
        UUID part = part(storekeeper, "2");
        mvc.perform(delete("/api/parts/" + part).header("Authorization", bearer(storekeeper)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/parts/" + part).header("Authorization", bearer(storekeeper)))
                .andExpect(status().isNotFound());
    }
}
