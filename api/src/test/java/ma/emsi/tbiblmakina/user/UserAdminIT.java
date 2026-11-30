package ma.emsi.tbiblmakina.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class UserAdminIT extends AbstractIntegrationTest {

    private User admin;

    @BeforeEach
    void setUp() {
        admin = createUser(RoleCode.ADMIN);
    }

    @Test
    void createsUserWithClientGeneratedIdAndCommonFields() throws Exception {
        UUID clientId = UuidV7.generate();
        String email = "Nouveau." + clientId.toString().substring(0, 8) + "@IT.test";

        mvc.perform(post("/api/admin/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(newUser(clientId, email, List.of("TECHNICIAN", "STOREKEEPER")))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/admin/users/" + clientId))
                .andExpect(jsonPath("$.id").value(clientId.toString()))
                .andExpect(jsonPath("$.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.roles.length()").value(2))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        User existing = createUser(RoleCode.OPERATOR);

        mvc.perform(post("/api/admin/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(newUser(null, existing.getEmail().toUpperCase(), List.of("OPERATOR")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_USED"));
    }

    @Test
    void rejectsWeakPassword() throws Exception {
        Map<String, Object> body = newUser(null, "weak-" + UUID.randomUUID() + "@it.test", List.of("OPERATOR"));
        body.put("password", "short");

        mvc.perform(post("/api/admin/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("password"));
    }

    @Test
    void updateWithStaleVersionIsRejected() throws Exception {
        User target = createUser(RoleCode.TECHNICIAN);
        Map<String, Object> body = updateBody(target, 0L);

        mvc.perform(put("/api/admin/users/" + target.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        // Même version 0 une seconde fois : quelqu'un a modifié entre-temps.
        mvc.perform(put("/api/admin/users/" + target.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
    }

    @Test
    void adminCannotRemoveOwnAdminRoleNorDeleteHimself() throws Exception {
        Map<String, Object> body = updateBody(admin, admin.getVersion());
        body.put("roles", List.of("TECHNICIAN"));

        mvc.perform(put("/api/admin/users/" + admin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SELF_LOCKOUT"));
        mvc.perform(delete("/api/admin/users/" + admin.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SELF_LOCKOUT"));
    }

    @Test
    void softDeletedUserDisappearsAndCannotLogIn() throws Exception {
        User target = createUser(RoleCode.OPERATOR);

        mvc.perform(delete("/api/admin/users/" + target.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/admin/users/" + target.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("email", target.getEmail(), "password", TEST_PASSWORD))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void searchIsPaginatedFilteredAndSorted() throws Exception {
        String marker = "zz" + UUID.randomUUID().toString().substring(0, 6);
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/admin/users").header("Authorization", bearer(admin))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(toJson(newUser(null, marker + i + "@it.test", List.of("TECHNICIAN")))))
                    .andExpect(status().isCreated());
        }

        JsonNode page = json(mvc.perform(get("/api/admin/users")
                        .param("q", marker).param("role", "TECHNICIAN")
                        .param("size", "2").param("sort", "email,desc")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andReturn());

        org.assertj.core.api.Assertions.assertThat(page.get("totalElements").asLong()).isEqualTo(3);
        org.assertj.core.api.Assertions.assertThat(page.get("content").size()).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(page.get("content").get(0).get("email").asText())
                .isEqualTo(marker + "2@it.test");
    }

    @Test
    void sortingOnForbiddenPropertyIsRejected() throws Exception {
        mvc.perform(get("/api/admin/users").param("sort", "passwordHash").header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SORT_PROPERTY"));
    }

    private static Map<String, Object> newUser(UUID id, String email, List<String> roles) {
        Map<String, Object> body = new HashMap<>();
        if (id != null) {
            body.put("id", id);
        }
        body.put("email", email);
        body.put("password", TEST_PASSWORD);
        body.put("firstName", "Salma");
        body.put("lastName", "Kettani");
        body.put("preferredLanguage", "ar");
        body.put("roles", roles);
        return body;
    }

    private static Map<String, Object> updateBody(User user, Long version) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", user.getEmail());
        body.put("firstName", "Modifié");
        body.put("lastName", user.getLastName());
        body.put("preferredLanguage", "fr");
        body.put("roles", user.roleCodes().stream().map(Enum::name).toList());
        body.put("active", true);
        body.put("version", version);
        return body;
    }
}
