package ma.emsi.tbiblmakina.auth;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import ma.emsi.tbiblmakina.security.JwtTokenService;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * EF-10, ADR 0008 : connexion au portail opérateur par matricule + PIN.
 * Verrouillage du compte, limitation par IP, réponse identique pour un matricule inconnu,
 * jeton réduit au rôle OPERATOR pour un compte multi-rôles.
 *
 * <p>Chaque test utilise sa propre adresse IP (la limitation par IP est partagée par le contexte).
 */
class PinLoginIT extends AbstractIntegrationTest {

    private static final String PIN = "4739";
    private static final String COOKIE = "tbl_refresh";
    private static final AtomicInteger IP_SEQ = new AtomicInteger(1);

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    JwtEncoder jwtEncoder;

    @Test
    void multiRoleAccountIsReducedToOperatorWithThirtyDaySession() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR, RoleCode.ADMIN, RoleCode.MAINTENANCE_MANAGER);
        String ip = nextIp();

        MvcResult result = pinLogin(ip, user.getEmployeeNumber(), PIN)
                .andExpect(status().isOk())
                .andExpect(cookie().httpOnly(COOKIE, true))
                .andExpect(cookie().maxAge(COOKIE, (int) Duration.ofDays(30).toSeconds()))
                .andReturn();
        String accessToken = json(result).get("accessToken").asText();

        var jwt = jwtDecoder.decode(accessToken);
        assertThat(jwt.getClaimAsString(JwtTokenService.CLAIM_AUTH_METHOD)).isEqualTo("pin");
        assertThat(jwt.getClaimAsStringList(JwtTokenService.CLAIM_ROLES)).containsExactly("OPERATOR");
        assertThat(jwt.getClaimAsStringList(JwtTokenService.CLAIM_PERMISSIONS))
                .containsExactlyInAnyOrder("EQUIPMENT_READ", "WORK_REQUEST_CREATE", "WORK_REQUEST_READ_OWN");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authMethod").value("PIN"))
                .andExpect(jsonPath("$.employeeNumber").value(user.getEmployeeNumber()))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("OPERATOR"))
                .andExpect(jsonPath("$.permissions[?(@ == 'USER_MANAGE')]").isEmpty());
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());

        // Le refresh conserve la portée PIN.
        Cookie refresh = result.getResponse().getCookie(COOKIE);
        MvcResult refreshed = mvc.perform(post("/api/auth/refresh").cookie(refresh))
                .andExpect(status().isOk())
                .andExpect(cookie().maxAge(COOKIE, (int) Duration.ofDays(30).toSeconds()))
                .andReturn();
        var refreshedJwt = jwtDecoder.decode(json(refreshed).get("accessToken").asText());
        assertThat(refreshedJwt.getClaimAsString(JwtTokenService.CLAIM_AUTH_METHOD)).isEqualTo("pin");
        assertThat(refreshedJwt.getClaimAsStringList(JwtTokenService.CLAIM_ROLES)).containsExactly("OPERATOR");
    }

    @Test
    void passwordLoginOfTheSameAccountKeepsAllRoles() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR, RoleCode.MAINTENANCE_MANAGER);

        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("email", user.getEmail(), "password", TEST_PASSWORD))))
                .andExpect(status().isOk()).andReturn();

        var jwt = jwtDecoder.decode(json(result).get("accessToken").asText());
        assertThat(jwt.getClaimAsString(JwtTokenService.CLAIM_AUTH_METHOD)).isEqualTo("password");
        assertThat(jwt.getClaimAsStringList(JwtTokenService.CLAIM_ROLES))
                .containsExactlyInAnyOrder("OPERATOR", "MAINTENANCE_MANAGER");
    }

    @Test
    void forgedPinTokenWithExtraAuthoritiesIsNarrowedByTheApi() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR, RoleCode.ADMIN);
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("tbiblmakina").subject(user.getId().toString()).issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .claim(JwtTokenService.CLAIM_ROLES, List.of("ADMIN", "OPERATOR"))
                .claim(JwtTokenService.CLAIM_PERMISSIONS, List.of("USER_MANAGE", "EQUIPMENT_READ"))
                .claim(JwtTokenService.CLAIM_AUTH_METHOD, "pin")
                .build();
        String forged = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + forged))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/equipment").header("Authorization", "Bearer " + forged))
                .andExpect(status().isOk());
    }

    @Test
    void accountIsLockedAfterFiveFailures() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR);
        String ip = nextIp();

        for (int i = 0; i < 5; i++) {
            pinLogin(ip, user.getEmployeeNumber(), "8152")
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }
        pinLogin(ip, user.getEmployeeNumber(), PIN)
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.lockedUntil").isNotEmpty());

        // Le verrouillage du PIN ne bloque pas la connexion par mot de passe du même compte.
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("email", user.getEmail(), "password", TEST_PASSWORD))))
                .andExpect(status().isOk());
    }

    @Test
    void unknownEmployeeNumberGetsExactlyTheSameResponsesAsAWrongPin() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR);
        String unknown = "UNK-" + UUID.randomUUID().toString().substring(0, 8);
        User withoutPin = createUser(RoleCode.OPERATOR);
        withoutPin.setEmployeeNumber("NOPIN-" + UUID.randomUUID().toString().substring(0, 6));
        userRepository.saveAndFlush(withoutPin);

        JsonNode wrongPin = json(pinLogin(nextIp(), user.getEmployeeNumber(), "8152")
                .andExpect(status().isUnauthorized()).andReturn());
        JsonNode unknownNumber = json(pinLogin(nextIp(), unknown, "8152")
                .andExpect(status().isUnauthorized()).andReturn());
        JsonNode noPin = json(pinLogin(nextIp(), withoutPin.getEmployeeNumber(), "8152")
                .andExpect(status().isUnauthorized()).andReturn());
        assertSameProblem(wrongPin, unknownNumber);
        assertSameProblem(wrongPin, noPin);

        // Le verrouillage aussi est indiscernable : un matricule inconnu passe en 423 au 5e échec.
        String ip = nextIp();
        for (int i = 0; i < 4; i++) {
            pinLogin(ip, unknown, "8152").andExpect(status().isUnauthorized());
            pinLogin(ip, user.getEmployeeNumber(), "8152").andExpect(status().isUnauthorized());
        }
        JsonNode lockedUnknown = json(pinLogin(ip, unknown, "8152").andExpect(status().isLocked()).andReturn());
        JsonNode lockedReal = json(pinLogin(ip, user.getEmployeeNumber(), "8152")
                .andExpect(status().isLocked()).andReturn());
        assertSameProblem(lockedReal, lockedUnknown);
        assertThat(lockedUnknown.has("lockedUntil")).isTrue();
    }

    @Test
    void addressIsThrottledAfterTwentyFailuresAcrossAllEmployeeNumbers() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR);
        String ip = nextIp();

        // Attaque « même PIN sur tous les matricules » : un essai par matricule.
        for (int i = 0; i < 20; i++) {
            pinLogin(ip, "SCAN-" + i + "-" + UUID.randomUUID().toString().substring(0, 4), "8152")
                    .andExpect(status().isUnauthorized());
        }
        pinLogin(ip, user.getEmployeeNumber(), PIN)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));

        // Une autre adresse n'est pas concernée.
        pinLogin(nextIp(), user.getEmployeeNumber(), PIN).andExpect(status().isOk());
    }

    @Test
    void spoofedForwardedForHeaderDoesNotBypassTheThrottle() throws Exception {
        String ip = nextIp();
        for (int i = 0; i < 20; i++) {
            mvc.perform(withIp(post("/api/auth/pin-login"), ip)
                            .header("X-Forwarded-For", "203.0.113." + i)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(Map.of("employeeNumber", "SPOOF-" + i, "pin", "8152"))))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(withIp(post("/api/auth/pin-login"), ip)
                        .header("X-Forwarded-For", "198.51.100.7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("employeeNumber", "SPOOF-X", "pin", "8152"))))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void successfulLoginsDoNotConsumeTheAddressBudget() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR);
        String ip = nextIp();
        for (int i = 0; i < 25; i++) {
            pinLogin(ip, user.getEmployeeNumber(), PIN).andExpect(status().isOk());
        }
    }

    @Test
    void mobileClientGetsThirtyDayRefreshTokenInBody() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR);
        Instant before = Instant.now();

        MvcResult result = mvc.perform(withIp(post("/api/auth/pin-login"), nextIp())
                        .header("X-Client", "mobile").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("employeeNumber", user.getEmployeeNumber(), "pin", PIN))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();
        Instant expiresAt = Instant.parse(json(result).get("refreshTokenExpiresAt").asText());
        assertThat(expiresAt).isAfter(before.plus(Duration.ofDays(29)));
    }

    @Test
    void removingThePinEndsTheSessionAtNextRefresh() throws Exception {
        User user = operatorWithPin(RoleCode.OPERATOR);
        Cookie refresh = pinLogin(nextIp(), user.getEmployeeNumber(), PIN)
                .andExpect(status().isOk()).andReturn().getResponse().getCookie(COOKIE);

        User reloaded = userRepository.findById(user.getId()).orElseThrow();
        reloaded.clearPin(Instant.now());
        userRepository.saveAndFlush(reloaded);

        mvc.perform(post("/api/auth/refresh").cookie(refresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
    }

    @Test
    void malformedPinIsAValidationError() throws Exception {
        mvc.perform(withIp(post("/api/auth/pin-login"), nextIp()).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("employeeNumber", "OP-1", "pin", "12a4"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    private static void assertSameProblem(JsonNode expected, JsonNode actual) {
        assertThat(actual.get("status")).isEqualTo(expected.get("status"));
        assertThat(actual.get("code")).isEqualTo(expected.get("code"));
        assertThat(actual.get("title")).isEqualTo(expected.get("title"));
        assertThat(actual.get("detail")).isEqualTo(expected.get("detail"));
        List<String> expectedKeys = new java.util.ArrayList<>();
        expected.fieldNames().forEachRemaining(expectedKeys::add);
        List<String> actualKeys = new java.util.ArrayList<>();
        actual.fieldNames().forEachRemaining(actualKeys::add);
        assertThat(actualKeys).containsExactlyInAnyOrderElementsOf(expectedKeys);
    }

    private User operatorWithPin(RoleCode... roles) {
        User user = createUser(roles);
        user.setEmployeeNumber("OP-" + UUID.randomUUID().toString().substring(0, 8));
        user.changePinHash(passwordEncoder.encode(PIN), Instant.now());
        return userRepository.saveAndFlush(user);
    }

    private ResultActions pinLogin(String ip, String employeeNumber, String pin) throws Exception {
        return mvc.perform(withIp(post("/api/auth/pin-login"), ip).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("employeeNumber", employeeNumber, "pin", pin))));
    }

    private static MockHttpServletRequestBuilder withIp(MockHttpServletRequestBuilder builder, String ip) {
        return builder.with(request -> {
            request.setRemoteAddr(ip);
            return request;
        });
    }

    private static String nextIp() {
        int n = IP_SEQ.getAndIncrement();
        return "10.77." + (n / 250) + "." + (n % 250 + 1);
    }
}
