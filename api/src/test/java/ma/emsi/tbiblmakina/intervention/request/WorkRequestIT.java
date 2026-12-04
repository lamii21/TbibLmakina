package ma.emsi.tbiblmakina.intervention.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

/** EF-10 à EF-12 : création, validation, rejet motivé et transformation des DI ; règle « les siennes ». */
class WorkRequestIT extends InterventionTestSupport {

    private User manager;
    private User operator;
    private UUID equipmentId;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        operator = createUser(RoleCode.OPERATOR);
        equipmentId = equipment(manager, "B");
    }

    @Test
    void stoppedMachineGoesDownAndRequestGetsAServerNumber() throws Exception {
        Instant observedAt = Instant.now().minus(30, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.SECONDS);
        createWorkRequest(operator, equipmentId, true, observedAt)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number", matchesPattern("^DI-\\d{4}-\\d{6}$")))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.source").value("WEB"))
                .andExpect(jsonPath("$.equipmentStopped").value(true))
                .andExpect(jsonPath("$.observedAt").value(observedAt.toString()))
                .andExpect(jsonPath("$.requestedBy.id").value(operator.getId().toString()));

        assertThat(equipmentState(manager, equipmentId).get("status").asText()).isEqualTo("DOWN");
    }

    @Test
    void runningMachineStaysRunning() throws Exception {
        workRequest(operator, equipmentId, false, Instant.now());
        assertThat(equipmentState(manager, equipmentId).get("status").asText()).isEqualTo("RUNNING");
    }

    @Test
    void requestCanBeCreatedFromTheScannedQrToken() throws Exception {
        String token = equipmentState(manager, equipmentId).get("qrToken").asText();
        mvc.perform(post("/api/work-requests").header("Authorization", bearer(operator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("qrToken", token, "description", "Bruit anormal", "equipmentStopped", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("QR"))
                .andExpect(jsonPath("$.equipment.id").value(equipmentId.toString()));
    }

    @Test
    void creationWithClientIdIsIdempotent() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> body = new HashMap<>(Map.of("id", id, "equipmentId", equipmentId,
                "description", "Fuite", "equipmentStopped", false));
        String first = json(mvc.perform(post("/api/work-requests").header("Authorization", bearer(operator))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated()).andReturn()).get("number").asText();
        mvc.perform(post("/api/work-requests").header("Authorization", bearer(operator))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(first));
    }

    @Test
    void observationInTheFutureIsRefused() throws Exception {
        createWorkRequest(operator, equipmentId, true, Instant.now().plus(1, ChronoUnit.HOURS))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_TIME_RANGE"));
    }

    @Test
    void operatorSeesOnlyHisOwnRequests() throws Exception {
        User other = createUser(RoleCode.OPERATOR);
        JsonNode mine = workRequest(operator, equipmentId, false, Instant.now());
        JsonNode theirs = workRequest(other, equipmentId, false, Instant.now());

        mvc.perform(get("/api/work-requests?equipmentId=" + equipmentId).header("Authorization", bearer(operator)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(mine.get("id").asText()));
        mvc.perform(get("/api/work-requests/" + theirs.get("id").asText()).header("Authorization", bearer(operator)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/work-requests?equipmentId=" + equipmentId).header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void requesterAddsPhotosWhileTheRequestIsNew() throws Exception {
        JsonNode request = workRequest(operator, equipmentId, false, Instant.now());
        String id = request.get("id").asText();
        mvc.perform(multipart("/api/work-requests/" + id + "/photos")
                        .file(new MockMultipartFile("file", "panne.png", "image/png", PNG))
                        .header("Authorization", bearer(operator)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("PHOTO"));
        mvc.perform(multipart("/api/work-requests/" + id + "/photos")
                        .file(new MockMultipartFile("file", "x.pdf", "application/pdf", "%PDF-1.7".getBytes()))
                        .header("Authorization", bearer(operator)))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(get("/api/work-requests/" + id).header("Authorization", bearer(operator)))
                .andExpect(jsonPath("$.photoCount").value(1));
    }

    @Test
    void rejectionNeedsAReasonRestoresTheMachineAndNotifiesTheRequester() throws Exception {
        JsonNode request = workRequest(operator, equipmentId, true, Instant.now().minus(5, ChronoUnit.MINUTES));
        String id = request.get("id").asText();

        mvc.perform(post("/api/work-requests/" + id + "/reject").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\" \",\"version\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/work-requests/" + id + "/reject").header("Authorization", bearer(operator))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\",\"version\":0}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/work-requests/" + id + "/reject").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("reason", "Doublon de la DI précédente",
                                "version", request.get("version").asLong()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Doublon de la DI précédente"))
                .andExpect(jsonPath("$.reviewedBy.id").value(manager.getId().toString()));

        assertThat(equipmentState(manager, equipmentId).get("status").asText()).isEqualTo("RUNNING");
        mvc.perform(get("/api/notifications").header("Authorization", bearer(operator)))
                .andExpect(jsonPath("$.content[0].type").value("WORK_REQUEST_REJECTED"))
                .andExpect(jsonPath("$.content[0].payload.reason").value("Doublon de la DI précédente"));
    }

    @Test
    void rejectingOneOfTwoStoppedRequestsKeepsTheMachineDown() throws Exception {
        JsonNode first = workRequest(operator, equipmentId, true, Instant.now().minus(10, ChronoUnit.MINUTES));
        workRequest(createUser(RoleCode.OPERATOR), equipmentId, true, Instant.now().minus(5, ChronoUnit.MINUTES));

        mvc.perform(post("/api/work-requests/" + first.get("id").asText() + "/reject")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("reason", "Doublon", "version", first.get("version").asLong()))))
                .andExpect(status().isOk());
        assertThat(equipmentState(manager, equipmentId).get("status").asText()).isEqualTo("DOWN");
    }

    @Test
    void aRequestGivesAtMostOneWorkOrder() throws Exception {
        User technician = createUser(RoleCode.TECHNICIAN);
        JsonNode request = workRequest(operator, equipmentId, true,
                Instant.now().minus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS));
        UUID workOrderId = convert(manager, request, technician);

        JsonNode converted = json(mvc.perform(get("/api/work-requests/" + request.get("id").asText())
                .header("Authorization", bearer(manager))).andReturn());
        assertThat(converted.get("status").asText()).isEqualTo("CONVERTED");
        assertThat(converted.get("workOrder").get("id").asText()).isEqualTo(workOrderId.toString());

        mvc.perform(post("/api/work-requests/" + request.get("id").asText() + "/convert")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("type", "CORRECTIVE", "version", converted.get("version").asLong()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_REQUEST_ALREADY_CONVERTED"));

        JsonNode workOrder = workOrder(manager, workOrderId);
        assertThat(workOrder.get("summary").get("status").asText()).isEqualTo("PLANNED");
        assertThat(workOrder.get("workRequestNumber").asText()).isEqualTo(request.get("number").asText());
        assertThat(Instant.parse(workOrder.get("summary").get("downtimeStart").asText()))
                .isEqualTo(Instant.parse(request.get("observedAt").asText()));
    }

    @Test
    void rejectedRequestCannotBeConverted() throws Exception {
        JsonNode request = workRequest(operator, equipmentId, false, Instant.now());
        JsonNode rejected = json(mvc.perform(post("/api/work-requests/" + request.get("id").asText() + "/reject")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("reason", "Hors périmètre", "version", 0))))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/work-requests/" + request.get("id").asText() + "/convert")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("type", "CORRECTIVE", "version", rejected.get("version").asLong()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_WORK_REQUEST_STATUS"));
    }

    @Test
    void acceptThenConvert() throws Exception {
        JsonNode request = workRequest(operator, equipmentId, false, Instant.now());
        JsonNode accepted = json(mvc.perform(post("/api/work-requests/" + request.get("id").asText() + "/accept")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("version", request.get("version").asLong()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andReturn());
        UUID workOrderId = convert(manager, accepted);
        JsonNode workOrder = workOrder(manager, workOrderId);
        // Sans technicien, l'OT reste NEW ; machine non arrêtée : pas de temps d'arrêt.
        assertThat(workOrder.get("summary").get("status").asText()).isEqualTo("NEW");
        assertThat(workOrder.get("summary").get("downtimeStart").isNull()).isTrue();
    }
}
