package ma.emsi.tbiblmakina.intervention;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.EquipmentTestSupport;
import ma.emsi.tbiblmakina.failurecode.FailureCode;
import ma.emsi.tbiblmakina.failurecode.FailureCodeRepository;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/** Fixtures des tests d'intégration du module Interventions (phase 3). */
public abstract class InterventionTestSupport extends EquipmentTestSupport {

    /** Plus petit en-tête PNG reconnu par la détection des octets magiques. */
    protected static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H',
            'D', 'R', 0, 0, 0, 1, 0, 0, 0, 1};

    @Autowired
    protected FailureCodeRepository failureCodeRepository;

    /** Équipement de criticité donnée, créé par l'API. */
    protected UUID equipment(User manager, String criticality) throws Exception {
        Map<String, Object> body = equipmentBody(createPlant().line1().getId(), null, uniqueCode("INT"));
        body.put("criticality", criticality);
        return createEquipment(manager, body);
    }

    protected JsonNode equipmentState(User user, UUID equipmentId) throws Exception {
        return json(mvc.perform(get("/api/equipment/" + equipmentId).header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn());
    }

    protected UUID failureCode(FailureCodeType type) {
        return failureCodeRepository.saveAndFlush(new FailureCode(type,
                type.name().substring(0, 3) + "-" + UUID.randomUUID().toString().substring(0, 8), "Code " + type)).getId();
    }

    protected ResultActions createWorkRequest(User operator, UUID equipmentId, boolean stopped, Instant observedAt)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("equipmentId", equipmentId);
        body.put("description", "Fuite d'huile sur le vérin principal");
        body.put("urgency", "HIGH");
        body.put("equipmentStopped", stopped);
        body.put("observedAt", observedAt);
        return mvc.perform(post("/api/work-requests").header("Authorization", bearer(operator))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    protected JsonNode workRequest(User operator, UUID equipmentId, boolean stopped, Instant observedAt) throws Exception {
        return json(createWorkRequest(operator, equipmentId, stopped, observedAt)
                .andExpect(status().isCreated()).andReturn());
    }

    /** Transforme la DI en OT planifié (technicien + date prévue) et renvoie l'id de l'OT. */
    protected UUID convert(User manager, JsonNode workRequest, User... technicians) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("type", "CORRECTIVE");
        body.put("priority", "HIGH");
        body.put("plannedStart", Instant.now().plus(1, ChronoUnit.HOURS));
        body.put("estimatedMinutes", 90);
        body.put("technicianIds", List.of(technicians).stream().map(User::getId).toList());
        body.put("version", workRequest.get("version").asLong());
        JsonNode converted = json(mvc.perform(post("/api/work-requests/" + workRequest.get("id").asText() + "/convert")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(body)))
                .andExpect(status().isOk()).andReturn());
        return UUID.fromString(converted.get("workOrder").get("id").asText());
    }

    /** OT créé directement (sans DI), affecté et planifié. */
    protected UUID plannedWorkOrder(User manager, UUID equipmentId, Instant downtimeStart, User... technicians)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("equipmentId", equipmentId);
        body.put("type", "CORRECTIVE");
        body.put("title", "Remplacement du joint");
        body.put("plannedStart", Instant.now().plus(2, ChronoUnit.HOURS));
        body.put("estimatedMinutes", 60);
        body.put("technicianIds", List.of(technicians).stream().map(User::getId).toList());
        body.put("downtimeStart", downtimeStart);
        return UUID.fromString(json(mvc.perform(post("/api/work-orders").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated()).andReturn()).get("summary").get("id").asText());
    }

    protected JsonNode workOrder(User user, UUID id) throws Exception {
        return json(mvc.perform(get("/api/work-orders/" + id).header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn());
    }

    protected long version(User user, UUID workOrderId) throws Exception {
        return workOrder(user, workOrderId).get("summary").get("version").asLong();
    }

    protected ResultActions transition(User user, UUID workOrderId, String to, Map<String, Object> extra)
            throws Exception {
        Map<String, Object> body = new HashMap<>(extra);
        body.put("to", to);
        body.putIfAbsent("version", version(managerView(), workOrderId));
        return mvc.perform(post("/api/work-orders/" + workOrderId + "/transitions").header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    protected ResultActions transition(User user, UUID workOrderId, String to) throws Exception {
        return transition(user, workOrderId, to, Map.of());
    }

    protected void report(User technician, UUID workOrderId, UUID cause, UUID remedy) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("causeCodeId", cause);
        body.put("remedyCodeId", remedy);
        body.put("actionReport", "Joint du vérin remplacé, essais OK");
        body.put("version", version(managerView(), workOrderId));
        mvc.perform(put("/api/work-orders/" + workOrderId + "/report").header("Authorization", bearer(technician))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isOk());
    }

    protected ResultActions labor(User technician, UUID workOrderId, Instant start, Instant end) throws Exception {
        return mvc.perform(post("/api/work-orders/" + workOrderId + "/labor").header("Authorization", bearer(technician))
                .contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("startedAt", start, "finishedAt", end))));
    }

    protected ResultActions upload(User user, UUID workOrderId, String kind) throws Exception {
        return mvc.perform(multipart("/api/work-orders/" + workOrderId + "/attachments")
                .file(new MockMultipartFile("file", "photo.png", "image/png", PNG))
                .param("kind", kind)
                .header("Authorization", bearer(user)));
    }

    private User managerView;

    /** Lecteur neutre (responsable) pour récupérer la version courante d'un OT. */
    protected User managerView() {
        if (managerView == null) {
            managerView = createUser(RoleCode.MAINTENANCE_MANAGER);
        }
        return managerView;
    }
}
