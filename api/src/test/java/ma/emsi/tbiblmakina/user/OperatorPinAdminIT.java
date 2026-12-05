package ma.emsi.tbiblmakina.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/** ADR 0008 : matricule et PIN des opérateurs, définis par l'administrateur. */
class OperatorPinAdminIT extends AbstractIntegrationTest {

    private User admin;

    @BeforeEach
    void setUp() {
        admin = createUser(RoleCode.ADMIN);
    }

    @Test
    void adminSetsEmployeeNumberAndPinWhichIsNeverReadable() throws Exception {
        String number = uniqueNumber();
        UUID id = createOperator(number);

        MvcResult result = mvc.perform(put("/api/admin/users/" + id + "/pin").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"4739\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeNumber").value(number))
                .andExpect(jsonPath("$.hasPin").value(true))
                .andExpect(jsonPath("$.pinUpdatedAt").isNotEmpty())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("4739").doesNotContain("argon2").doesNotContainIgnoringCase("pinHash");
        assertThat(userRepository.findById(id).orElseThrow().getPinHash()).startsWith("$argon2id$");

        mvc.perform(post("/api/auth/pin-login").contentType(MediaType.APPLICATION_JSON)
                        .with(r -> { r.setRemoteAddr("10.66.0.1"); return r; })
                        .content(toJson(Map.of("employeeNumber", number.toLowerCase(), "pin", "4739"))))
                .andExpect(status().isOk());
    }

    @Test
    void trivialPinsAreRefused() throws Exception {
        UUID id = createOperator(uniqueNumber());
        for (String pin : List.of("0000", "1234", "1111", "2580", "1212")) {
            mvc.perform(put("/api/admin/users/" + id + "/pin").header("Authorization", bearer(admin))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"" + pin + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("PIN_TOO_WEAK"));
        }
    }

    @Test
    void pinRequiresOperatorRoleAndEmployeeNumber() throws Exception {
        User technician = createUser(RoleCode.TECHNICIAN);
        mvc.perform(put("/api/admin/users/" + technician.getId() + "/pin").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"4739\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PIN_REQUIRES_OPERATOR"));

        User operator = createUser(RoleCode.OPERATOR);
        mvc.perform(put("/api/admin/users/" + operator.getId() + "/pin").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"4739\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PIN_REQUIRES_EMPLOYEE_NUMBER"));
    }

    @Test
    void employeeNumberIsUniqueIgnoringCase() throws Exception {
        String number = uniqueNumber();
        createOperator(number);
        mvc.perform(post("/api/admin/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(operatorBody(number.toLowerCase()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMPLOYEE_NUMBER_ALREADY_USED"));
    }

    @Test
    void resettingThePinRevokesOpenPinSessions() throws Exception {
        String number = uniqueNumber();
        UUID id = createOperator(number);
        setPin(id, "4739");
        Cookie refresh = mvc.perform(post("/api/auth/pin-login").contentType(MediaType.APPLICATION_JSON)
                        .with(r -> { r.setRemoteAddr("10.66.0.2"); return r; })
                        .content(toJson(Map.of("employeeNumber", number, "pin", "4739"))))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("tbl_refresh");

        setPin(id, "8152");

        mvc.perform(post("/api/auth/refresh").cookie(refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateWithoutEmployeeNumberKeepsItAndBlankRemovesItWithThePin() throws Exception {
        String number = uniqueNumber();
        UUID id = createOperator(number);
        setPin(id, "4739");

        Map<String, Object> body = updateBody(id, null);
        mvc.perform(put("/api/admin/users/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeNumber").value(number))
                .andExpect(jsonPath("$.hasPin").value(true));

        mvc.perform(put("/api/admin/users/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(updateBody(id, ""))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeNumber").doesNotExist())
                .andExpect(jsonPath("$.hasPin").value(false));
    }

    @Test
    void adminCanRemoveThePin() throws Exception {
        UUID id = createOperator(uniqueNumber());
        setPin(id, "4739");
        mvc.perform(delete("/api/admin/users/" + id + "/pin").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPin").value(false));
    }

    private void setPin(UUID id, String pin) throws Exception {
        mvc.perform(put("/api/admin/users/" + id + "/pin").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"" + pin + "\"}"))
                .andExpect(status().isOk());
    }

    private Map<String, Object> updateBody(UUID id, String employeeNumber) throws Exception {
        var current = json(mvc.perform(get("/api/admin/users/" + id).header("Authorization", bearer(admin)))
                .andReturn());
        Map<String, Object> body = new HashMap<>();
        body.put("email", current.get("email").asText());
        body.put("firstName", "Opé");
        body.put("lastName", "Rateur");
        body.put("preferredLanguage", "ar");
        body.put("roles", List.of("OPERATOR"));
        body.put("active", true);
        body.put("version", current.get("version").asLong());
        body.put("employeeNumber", employeeNumber);
        return body;
    }

    private UUID createOperator(String number) throws Exception {
        return UUID.fromString(json(mvc.perform(post("/api/admin/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(operatorBody(number))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeNumber").value(number))
                .andExpect(jsonPath("$.hasPin").value(false))
                .andReturn()).get("id").asText());
    }

    private static Map<String, Object> operatorBody(String number) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", "op-" + UUID.randomUUID().toString().substring(0, 8) + "@it.test");
        body.put("password", TEST_PASSWORD);
        body.put("firstName", "Opé");
        body.put("lastName", "Rateur");
        body.put("roles", List.of("OPERATOR"));
        body.put("employeeNumber", number);
        return body;
    }

    private static String uniqueNumber() {
        return "OP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
