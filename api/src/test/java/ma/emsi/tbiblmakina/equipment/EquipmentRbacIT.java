package ma.emsi.tbiblmakina.equipment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

/**
 * ENF-21 / matrice §3.1 pour le module Équipements, contrôlée côté API :
 * lecture pour les 6 rôles, écriture pour responsable et admin, relevés pour technicien,
 * responsable et admin (ADR 0005).
 */
class EquipmentRbacIT extends EquipmentTestSupport {

    private Plant plant;
    private UUID equipmentId;
    private UUID meterId;

    @BeforeEach
    void setUp() throws Exception {
        plant = createPlant();
        User manager = manager();
        equipmentId = createEquipment(manager, plant.line1().getId(), null, uniqueCode("RBAC"));
        meterId = UUID.fromString(json(mvc.perform(post("/api/equipment/" + equipmentId + "/meters")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("name", "Heures", "kind", "COUNTER", "unit", "h"))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText());
    }

    @Test
    void anonymousRequestsAreRejectedWithTheUniformErrorFormat() throws Exception {
        mvc.perform(get("/api/equipment"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mvc.perform(get("/api/equipment/tree")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/equipment/" + equipmentId + "/qr.png")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "{0} lit les équipements")
    @EnumSource(RoleCode.class)
    void everyRoleCanReadEquipment(RoleCode role) throws Exception {
        String token = bearer(createUser(role));
        mvc.perform(get("/api/equipment").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/equipment/tree").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/equipment/" + equipmentId).header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/equipment/" + equipmentId + "/meters").header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/equipment/" + equipmentId + "/documents").header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/equipment/" + equipmentId + "/history").header("Authorization", token))
                .andExpect(status().isOk());
    }

    @ParameterizedTest(name = "{0} ne modifie pas les équipements")
    @EnumSource(value = RoleCode.class, names = {"TECHNICIAN", "OPERATOR", "STOREKEEPER", "MANAGEMENT"})
    void onlyManagerAndAdminWriteEquipment(RoleCode role) throws Exception {
        String token = bearer(createUser(role));
        mvc.perform(post("/api/equipment").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(equipmentBody(plant.line1().getId(), null, uniqueCode("NO")))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mvc.perform(delete("/api/equipment/" + equipmentId).header("Authorization", token))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/equipment/labels").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("ids", List.of(equipmentId)))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/equipment/" + equipmentId + "/meters").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("name", "Cycles", "kind", "COUNTER", "unit", "cycles"))))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/equipment/" + equipmentId + "/documents")
                        .file(new MockMultipartFile("file", "n.pdf", "application/pdf", "%PDF-1.7".getBytes()))
                        .param("docType", "MANUAL").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} crée et modifie les équipements")
    @EnumSource(value = RoleCode.class, names = {"MAINTENANCE_MANAGER", "ADMIN"})
    void managerAndAdminWriteEquipment(RoleCode role) throws Exception {
        String token = bearer(createUser(role));
        mvc.perform(post("/api/equipment").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(equipmentBody(plant.line1().getId(), null, uniqueCode("OK")))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/equipment/labels").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("ids", List.of(equipmentId)))))
                .andExpect(status().isOk());
    }

    @ParameterizedTest(name = "{0} saisit un relevé")
    @EnumSource(value = RoleCode.class, names = {"TECHNICIAN", "MAINTENANCE_MANAGER", "ADMIN"})
    void technicianManagerAndAdminEnterMeterReadings(RoleCode role) throws Exception {
        mvc.perform(post("/api/meters/" + meterId + "/readings").header("Authorization", bearer(createUser(role)))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("value", 100))))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest(name = "{0} ne saisit pas de relevé")
    @EnumSource(value = RoleCode.class, names = {"OPERATOR", "STOREKEEPER", "MANAGEMENT"})
    void otherRolesCannotEnterMeterReadings(RoleCode role) throws Exception {
        String token = bearer(createUser(role));
        mvc.perform(post("/api/meters/" + meterId + "/readings").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("value", 100))))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/meters/readings/import")
                        .file(new MockMultipartFile("file", "r.csv", "text/csv", "X;Heures;1;2026-01-01T00:00:00Z".getBytes()))
                        .header("Authorization", token))
                .andExpect(status().isForbidden());
    }
}
