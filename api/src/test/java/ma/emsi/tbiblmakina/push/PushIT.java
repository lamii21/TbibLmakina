package ma.emsi.tbiblmakina.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.RecordingPushSender;
import ma.emsi.tbiblmakina.support.RecordingPushSender.Sent;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** EF-45, ADR 0014 : le téléphone enregistré reçoit les affectations après le commit, et seulement lui. */
class PushIT extends InterventionTestSupport {

    private static final long WAIT = 5_000;
    private static final long SILENCE = 1_500;

    @Autowired
    private RecordingPushSender pushSender;

    @Autowired
    private JdbcTemplate jdbc;

    private User manager;
    private User technician;
    private UUID equipmentId;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
        equipmentId = equipment(manager, "B");
    }

    private static String token() {
        return "fcm-" + UUID.randomUUID();
    }

    private ResultActions register(User user, String token) throws Exception {
        return mvc.perform(put("/api/me/push-device").header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("token", token, "platform", "ANDROID"))));
    }

    private int activeDevices(String token) {
        return jdbc.queryForObject("SELECT count(*) FROM push_devices WHERE token = ? AND deleted_at IS NULL",
                Integer.class, token);
    }

    @Test
    void theRegisteredPhoneReceivesAnUrgentAssignmentInItsOwnerLanguage() throws Exception {
        String token = token();
        register(technician, token).andExpect(status().isNoContent());
        register(technician, token).andExpect(status().isNoContent()); // idempotent
        assertThat(activeDevices(token)).isEqualTo(1);

        // DI « machine non arrêtée » transformée en OT HIGH affecté au technicien.
        JsonNode request = workRequest(createUser(RoleCode.OPERATOR), equipmentId, false, Instant.now());
        UUID workOrderId = convert(manager, request, technician);

        Sent sent = pushSender.next(token, WAIT);
        assertThat(sent).isNotNull();
        assertThat(sent.message().urgent()).isTrue();
        assertThat(sent.message().title()).startsWith("OT urgent : OT-");
        assertThat(sent.message().data()).containsEntry("workOrderId", workOrderId.toString());
    }

    @Test
    void aTokenBelongsToTheLastUserWhoSignedInOnThePhoneUntilUnregistered() throws Exception {
        String token = token();
        User colleague = createUser(RoleCode.TECHNICIAN);
        register(technician, token).andExpect(status().isNoContent());
        register(colleague, token).andExpect(status().isNoContent());
        assertThat(activeDevices(token)).isEqualTo(1);

        plannedWorkOrder(manager, equipmentId, null, technician);
        assertThat(pushSender.next(token, SILENCE)).as("the previous user no longer gets pushes").isNull();
        plannedWorkOrder(manager, equipmentId, null, colleague);
        assertThat(pushSender.next(token, WAIT)).isNotNull();

        // Un autre utilisateur ne peut pas retirer le jeton ; son propriétaire, si.
        mvc.perform(delete("/api/me/push-device").header("Authorization", bearer(technician))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("token", token))))
                .andExpect(status().isNoContent());
        assertThat(activeDevices(token)).isEqualTo(1);
        mvc.perform(delete("/api/me/push-device").header("Authorization", bearer(colleague))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("token", token))))
                .andExpect(status().isNoContent());
        assertThat(activeDevices(token)).isZero();
        plannedWorkOrder(manager, equipmentId, null, colleague);
        assertThat(pushSender.next(token, SILENCE)).isNull();
    }

    @Test
    void aTokenDeclaredInvalidByFcmIsForgotten() throws Exception {
        String token = token();
        register(technician, token).andExpect(status().isNoContent());
        pushSender.declareInvalid(token);

        plannedWorkOrder(manager, equipmentId, null, technician);
        assertThat(pushSender.next(token, WAIT)).isNotNull();
        long deadline = System.currentTimeMillis() + WAIT;
        while (activeDevices(token) > 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
        }
        assertThat(activeDevices(token)).isZero();
    }

    @Test
    void aRemoteSignOutStopsThePushesOfALostPhone() throws Exception {
        String token = token();
        register(technician, token).andExpect(status().isNoContent());
        mvc.perform(post("/api/admin/users/" + technician.getId() + "/revoke-sessions")
                        .header("Authorization", bearer(createUser(RoleCode.ADMIN))))
                .andExpect(status().isOk());
        assertThat(activeDevices(token)).isZero();
    }

    @Test
    void registrationNeedsAnAuthenticatedUserAndAValidBody() throws Exception {
        mvc.perform(put("/api/me/push-device").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("token", token(), "platform", "ANDROID"))))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/me/push-device").header("Authorization", bearer(technician))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("token", " ", "platform", "ANDROID"))))
                .andExpect(status().isBadRequest());
    }
}
