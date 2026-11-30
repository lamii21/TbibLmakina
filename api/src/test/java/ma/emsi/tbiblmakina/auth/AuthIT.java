package ma.emsi.tbiblmakina.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/** ENF-20 : JWT 15 min + refresh token (cookie web 7 j / corps mobile 30 j), rotation, logout, verrouillage. */
class AuthIT extends AbstractIntegrationTest {

    private static final String COOKIE = "tbl_refresh";

    @Test
    void passwordsAreHashedWithArgon2id() {
        User user = createUser(RoleCode.TECHNICIAN);
        assertThat(userRepository.findById(user.getId()).orElseThrow().getPasswordHash()).startsWith("$argon2id$");
    }

    @Test
    void webLoginReturnsAccessTokenAndHttpOnlyRefreshCookie() throws Exception {
        User user = createUser(RoleCode.MAINTENANCE_MANAGER);

        MvcResult result = login(user.getEmail(), TEST_PASSWORD, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(cookie().httpOnly(COOKIE, true))
                .andExpect(cookie().secure(COOKIE, true))
                .andExpect(cookie().path(COOKIE, "/api/auth"))
                .andExpect(cookie().maxAge(COOKIE, (int) Duration.ofDays(7).toSeconds()))
                .andReturn();

        assertThat(result.getResponse().getHeader("Set-Cookie")).contains("SameSite=Strict");
    }

    @Test
    void mobileLoginReturnsRefreshTokenInBodyValidThirtyDays() throws Exception {
        User user = createUser(RoleCode.TECHNICIAN);

        MvcResult result = login(user.getEmail(), TEST_PASSWORD, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andReturn();

        Instant expiresAt = Instant.parse(json(result).get("refreshTokenExpiresAt").asText());
        assertThat(expiresAt).isCloseTo(Instant.now().plus(Duration.ofDays(30)), within(1, ChronoUnit.MINUTES));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveSameError() throws Exception {
        User user = createUser(RoleCode.TECHNICIAN);

        login(user.getEmail(), "wrong-password-1", false)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        login("nobody@it.test", "wrong-password-1", false)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void accountIsLockedAfterFiveFailures() throws Exception {
        User user = createUser(RoleCode.OPERATOR);
        for (int i = 0; i < 5; i++) {
            login(user.getEmail(), "wrong-password-" + i, false).andExpect(status().isUnauthorized());
        }

        login(user.getEmail(), TEST_PASSWORD, false)
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
    }

    @Test
    void disabledAccountCannotLogIn() throws Exception {
        User user = createUser(RoleCode.OPERATOR);
        user.setActive(false);
        userRepository.saveAndFlush(user);

        login(user.getEmail(), TEST_PASSWORD, false)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    void loginValidationErrorsUseUniformFormat() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'password')]").exists());
    }

    @Test
    void meReturnsProfileRolesAndPermissions() throws Exception {
        User user = createUser(RoleCode.ADMIN);
        String accessToken = json(login(user.getEmail(), TEST_PASSWORD, false).andReturn()).get("accessToken").asText();

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"))
                .andExpect(jsonPath("$.permissions[?(@ == 'USER_MANAGE')]").exists());
    }

    @Test
    void webRefreshRotatesCookieAndOldCookieReuseRevokesFamily() throws Exception {
        User user = createUser(RoleCode.TECHNICIAN);
        Cookie first = login(user.getEmail(), TEST_PASSWORD, false).andReturn().getResponse().getCookie(COOKIE);

        MvcResult refreshed = mvc.perform(post("/api/auth/refresh").cookie(first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();
        Cookie second = refreshed.getResponse().getCookie(COOKIE);
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        // Rejouer l'ancien jeton = vol présumé : refus et révocation de toute la famille.
        mvc.perform(post("/api/auth/refresh").cookie(first))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));
        mvc.perform(post("/api/auth/refresh").cookie(second))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
    }

    @Test
    void mobileRefreshUsesBodyAndKeepsThirtyDayLifetime() throws Exception {
        User user = createUser(RoleCode.TECHNICIAN);
        String refreshToken = json(login(user.getEmail(), TEST_PASSWORD, true).andReturn()).get("refreshToken").asText();

        MvcResult result = mvc.perform(post("/api/auth/refresh").header("X-Client", "mobile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode body = json(result);
        assertThat(body.get("refreshToken").asText()).isNotEqualTo(refreshToken);
        assertThat(Instant.parse(body.get("refreshTokenExpiresAt").asText()))
                .isCloseTo(Instant.now().plus(Duration.ofDays(30)), within(1, ChronoUnit.MINUTES));
    }

    @Test
    void refreshWithoutTokenIsRejected() throws Exception {
        mvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_MISSING"));
    }

    @Test
    void logoutRevokesRefreshTokenAndClearsCookie() throws Exception {
        User user = createUser(RoleCode.STOREKEEPER);
        Cookie cookie = login(user.getEmail(), TEST_PASSWORD, false).andReturn().getResponse().getCookie(COOKIE);

        mvc.perform(post("/api/auth/logout").cookie(cookie))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(COOKIE, 0));

        mvc.perform(post("/api/auth/refresh").cookie(cookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
    }

    @Test
    void adminCanRevokeAllSessionsOfALostMobile() throws Exception {
        User admin = createUser(RoleCode.ADMIN);
        User technician = createUser(RoleCode.TECHNICIAN);
        String refreshToken = json(login(technician.getEmail(), TEST_PASSWORD, true).andReturn())
                .get("refreshToken").asText();

        mvc.perform(post("/api/admin/users/" + technician.getId() + "/revoke-sessions")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revoked").value(1));

        mvc.perform(post("/api/auth/refresh").header("X-Client", "mobile").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions login(String email, String password, boolean mobile)
            throws Exception {
        var request = post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("email", email, "password", password)));
        if (mobile) {
            request.header("X-Client", "mobile");
        }
        return mvc.perform(request);
    }
}
