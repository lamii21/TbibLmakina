package ma.emsi.tbiblmakina.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import javax.crypto.spec.SecretKeySpec;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;

/**
 * Critère d'acceptation « Sécurité » (§10.3) et ENF-21 : le RBAC est appliqué par l'API.
 * Un TECHNICIAN (et tout rôle autre qu'ADMIN) ne peut accéder à aucun endpoint d'administration.
 */
class RbacIT extends AbstractIntegrationTest {

    private static final UUID ANY_ID = UUID.fromString("01936a00-0000-7000-8000-00000000ffff");
    private static final String SITE_BODY = """
            {"code":"RBAC1","name":"Site RBAC","city":"Rabat","version":0}""";
    private static final String AREA_BODY = """
            {"siteId":"01936a00-0000-7000-8000-00000000ffff","code":"L1","name":"Ligne","type":"LINE","version":0}""";
    private static final String USER_BODY = """
            {"email":"new.user@it.test","password":"Passw0rd-Test!","firstName":"N","lastName":"U","roles":["TECHNICIAN"]}""";

    /** Tous les endpoints réservés à ADMIN. */
    static List<MockHttpServletRequestBuilder> adminEndpoints() {
        return List.of(
                get("/api/admin/users"),
                get("/api/admin/users/" + ANY_ID),
                post("/api/admin/users").contentType(MediaType.APPLICATION_JSON).content(USER_BODY),
                put("/api/admin/users/" + ANY_ID).contentType(MediaType.APPLICATION_JSON).content(USER_BODY),
                delete("/api/admin/users/" + ANY_ID),
                post("/api/admin/users/" + ANY_ID + "/revoke-sessions"),
                post("/api/admin/users/" + ANY_ID + "/unlock"),
                put("/api/admin/users/" + ANY_ID + "/pin").contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"4739\"}"),
                delete("/api/admin/users/" + ANY_ID + "/pin"),
                get("/api/admin/roles"),
                post("/api/sites").contentType(MediaType.APPLICATION_JSON).content(SITE_BODY),
                put("/api/sites/" + ANY_ID).contentType(MediaType.APPLICATION_JSON).content(SITE_BODY),
                delete("/api/sites/" + ANY_ID),
                post("/api/areas").contentType(MediaType.APPLICATION_JSON).content(AREA_BODY),
                put("/api/areas/" + ANY_ID).contentType(MediaType.APPLICATION_JSON).content(AREA_BODY),
                delete("/api/areas/" + ANY_ID));
    }

    static Stream<Arguments> nonAdminRolesTimesAdminEndpoints() {
        List<Arguments> args = new ArrayList<>();
        for (RoleCode role : RoleCode.values()) {
            if (role == RoleCode.ADMIN) {
                continue;
            }
            for (MockHttpServletRequestBuilder endpoint : adminEndpoints()) {
                args.add(Arguments.of(role, endpoint));
            }
        }
        return args.stream();
    }

    static Stream<MockHttpServletRequestBuilder> adminEndpointsStream() {
        return adminEndpoints().stream();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("nonAdminRolesTimesAdminEndpoints")
    void nonAdminRolesGet403OnAdminEndpoints(RoleCode role, MockHttpServletRequestBuilder request) throws Exception {
        User user = createUser(role);

        mvc.perform(request.header("Authorization", bearer(user)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @ParameterizedTest(name = "anonyme -> {0}")
    @MethodSource("adminEndpointsStream")
    void anonymousGets401OnAdminEndpoints(MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void technicianCanReadReferentialsButNotUsers() throws Exception {
        User technician = createUser(RoleCode.TECHNICIAN);

        mvc.perform(get("/api/sites").header("Authorization", bearer(technician))).andExpect(status().isOk());
        mvc.perform(get("/api/areas").header("Authorization", bearer(technician))).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("TECHNICIAN"))
                .andExpect(jsonPath("$.permissions[?(@ == 'USER_MANAGE')]").isEmpty());
        mvc.perform(get("/api/admin/users").header("Authorization", bearer(technician)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdminEndpoints() throws Exception {
        User admin = createUser(RoleCode.ADMIN);

        mvc.perform(get("/api/admin/users").header("Authorization", bearer(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/admin/roles").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));
    }

    /** Un technicien ne peut pas se fabriquer un jeton ADMIN : la signature est vérifiée. */
    @Test
    void forgedTokenWithAdminRoleIsRejected() throws Exception {
        User technician = createUser(RoleCode.TECHNICIAN);
        byte[] wrongSecret = "attacker-secret-0123456789abcdefghijklmnop".getBytes(StandardCharsets.UTF_8);
        NimbusJwtEncoder attackerEncoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(new SecretKeySpec(wrongSecret, "HmacSHA256")));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("tbiblmakina").subject(technician.getId().toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600))
                .claim("roles", List.of("ADMIN")).claim("perms", List.of("USER_MANAGE"))
                .build();
        String forged = attackerEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }
}
