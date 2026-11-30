package ma.emsi.tbiblmakina.site;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Sites et ateliers/lignes : lecture pour tous, écriture ADMIN, règles de hiérarchie. */
class ReferentialIT extends AbstractIntegrationTest {

    @Test
    void adminBuildsSiteWorkshopAndLineThatEveryoneCanRead() throws Exception {
        User admin = createUser(RoleCode.ADMIN);
        User operator = createUser(RoleCode.OPERATOR);
        String code = "S" + UUID.randomUUID().toString().substring(0, 6);

        String siteId = json(mvc.perform(post("/api/sites").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("code", code, "name", "Usine d'Agadir", "city", "Agadir"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code.toUpperCase()))
                .andReturn()).get("id").asText();

        String workshopId = json(mvc.perform(post("/api/areas").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("siteId", siteId, "code", "ATL", "name", "Atelier", "type", "WORKSHOP"))))
                .andExpect(status().isCreated())
                .andReturn()).get("id").asText();

        mvc.perform(post("/api/areas").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("siteId", siteId, "parentId", workshopId, "code", "L1",
                                "name", "Ligne 1", "type", "LINE", "productionValuePerHour", 3500))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parent.id").value(workshopId))
                .andExpect(jsonPath("$.productionValuePerHour").value(3500));

        mvc.perform(get("/api/areas").param("siteId", siteId).param("type", "LINE")
                        .header("Authorization", bearer(operator)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].site.code").value(code.toUpperCase()));

        // Un site qui contient des ateliers ne peut pas être supprimé.
        mvc.perform(delete("/api/sites/" + siteId).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESOURCE_IN_USE"));
    }

    @Test
    void aWorkshopCannotHaveAParent() throws Exception {
        User admin = createUser(RoleCode.ADMIN);
        String code = "S" + UUID.randomUUID().toString().substring(0, 6);
        String siteId = json(mvc.perform(post("/api/sites").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("code", code, "name", "Site")))).andReturn()).get("id").asText();
        String workshopId = json(mvc.perform(post("/api/areas").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("siteId", siteId, "code", "W1", "name", "W", "type", "WORKSHOP"))))
                .andReturn()).get("id").asText();

        mvc.perform(post("/api/areas").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("siteId", siteId, "parentId", workshopId, "code", "W2",
                                "name", "W2", "type", "WORKSHOP"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_HIERARCHY"));
    }

    @Test
    void duplicateSiteCodeIsRejectedCaseInsensitively() throws Exception {
        User admin = createUser(RoleCode.ADMIN);
        String code = "dup" + UUID.randomUUID().toString().substring(0, 5);
        mvc.perform(post("/api/sites").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("code", code, "name", "A")))).andExpect(status().isCreated());

        mvc.perform(post("/api/sites").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("code", code.toUpperCase(), "name", "B"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODE_ALREADY_USED"));
    }
}
