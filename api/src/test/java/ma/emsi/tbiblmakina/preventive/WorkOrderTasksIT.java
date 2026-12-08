package ma.emsi.tbiblmakina.preventive;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.organization.OrganizationTime;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/** Saisie de la gamme opératoire sur un OT préventif (EF-23) et DI depuis une étape (ADR 0011). */
class WorkOrderTasksIT extends PreventiveTestSupport {

    @Autowired
    private PreventiveGenerator generator;

    @Autowired
    private OrganizationTime organizationTime;

    private User manager;
    private User technician;
    private UUID workOrderId;
    private JsonNode tasks;

    @BeforeEach
    void preventiveWorkOrder() throws Exception {
        manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
        UUID equipmentId = equipment(manager, "B");
        Map<String, Object> body = calendarPlan(equipmentId, 30, organizationTime.today().toString());
        body.put("defaultTechnicianId", technician.getId());
        UUID planId = planId(createPlan(manager, body));
        workOrderId = generator.generateNow(planId).workOrder().id();
        tasks = tasks(technician);
    }

    @Test
    void theRoutineIsFilledDuringTheWorkAndDoneRequiresEveryStep() throws Exception {
        UUID check = id(0);
        UUID measure = id(1);
        UUID photo = id(2);

        // Avant le démarrage : non modifiable.
        updateTask(technician, check, Map.of("checked", true)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TASK_NOT_EDITABLE"));

        transition(technician, workOrderId, "IN_PROGRESS").andExpect(status().isOk());
        updateTask(technician, check, Map.of("checked", true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(jsonPath("$.doneBy.id").value(technician.getId().toString()));

        // Valeur hors seuil (2 à 4 bar) : signalée.
        updateTask(technician, measure, Map.of("measuredValue", new BigDecimal("4.6"), "comment", "Pression élevée"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outOfRange").value(true))
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(jsonPath("$.comment").value("Pression élevée"));
        updateTask(technician, measure, Map.of("measuredValue", new BigDecimal("3.1")))
                .andExpect(jsonPath("$.outOfRange").value(false));
        updateTask(technician, measure, Map.of("checked", true)).andExpect(status().isBadRequest());

        report(technician, workOrderId, null, null);
        labor(technician, workOrderId, Instant.now().minus(40, ChronoUnit.MINUTES), Instant.now().minus(1, ChronoUnit.MINUTES))
                .andExpect(status().isOk());
        transition(technician, workOrderId, "DONE").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("TASKS_INCOMPLETE"))
                .andExpect(jsonPath("$.incompleteTasks").value(1));

        mvc.perform(multipart("/api/work-orders/" + workOrderId + "/tasks/" + photo + "/photo")
                        .file(new MockMultipartFile("file", "filtre.png", "image/png", PNG))
                        .header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(jsonPath("$.photo.kind").value("TASK_PHOTO"));

        JsonNode detail = workOrder(manager, workOrderId);
        assertThat(detail.get("tasks").get("total").asLong()).isEqualTo(3);
        assertThat(detail.get("tasks").get("done").asLong()).isEqualTo(3);
        assertThat(detail.get("preventivePlan").get("name").asText()).startsWith("Graissage");

        transition(technician, workOrderId, "DONE").andExpect(status().isOk());
        updateTask(technician, check, Map.of("checked", false)).andExpect(status().isConflict());
    }

    @Test
    void aTechnicianOnlyFillsTheRoutineOfHisWorkOrders() throws Exception {
        transition(technician, workOrderId, "IN_PROGRESS").andExpect(status().isOk());
        User other = createUser(RoleCode.TECHNICIAN);
        updateTask(other, id(0), Map.of("checked", true)).andExpect(status().isNotFound());
        mvc.perform(get("/api/work-orders/" + workOrderId + "/tasks").header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        // Le responsable peut saisir pour l'équipe.
        updateTask(manager, id(0), Map.of("checked", true)).andExpect(status().isOk());
    }

    @Test
    void aWorkRequestCanBeCreatedFromAStepOnce() throws Exception {
        transition(technician, workOrderId, "IN_PROGRESS").andExpect(status().isOk());
        updateTask(technician, id(1), Map.of("measuredValue", new BigDecimal("1.2"))).andExpect(status().isOk());

        Map<String, Object> body = new HashMap<>();
        body.put("urgency", "HIGH");
        body.put("equipmentStopped", false);
        body.put("source", "MOBILE");
        JsonNode request = json(taskWorkRequest(technician, id(1), body).andExpect(status().isCreated()).andReturn());
        assertThat(request.get("source").asText()).isEqualTo("MOBILE");
        assertThat(request.get("description").asText()).contains("Pression d'huile").contains("1.2 bar").contains("[2 ; 4]");

        JsonNode step = tasks(technician).get(1);
        assertThat(step.get("workRequest").get("number").asText()).isEqualTo(request.get("number").asText());
        taskWorkRequest(technician, id(1), body).andExpect(status().isConflict());

        // Magasinier : pas le droit de créer une DI. Opérateur : ne voit pas l'OT.
        taskWorkRequest(createUser(RoleCode.STOREKEEPER), id(0), body).andExpect(status().isForbidden());
        taskWorkRequest(createUser(RoleCode.OPERATOR), id(0), body).andExpect(status().isNotFound());
        // Source IOT : réservée aux alertes.
        body.put("source", "IOT");
        taskWorkRequest(technician, id(0), body).andExpect(status().isBadRequest());
    }

    @Test
    void theIotSourceIsRefusedOnThePublicWorkRequestEndpoint() throws Exception {
        UUID equipmentId = UUID.fromString(workOrder(manager, workOrderId).get("summary").get("equipment").get("id").asText());
        Map<String, Object> body = new HashMap<>();
        body.put("equipmentId", equipmentId);
        body.put("description", "Signalement forgé");
        body.put("equipmentStopped", false);
        body.put("source", "IOT");
        mvc.perform(post("/api/work-requests").header("Authorization", bearer(technician))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aStepPhotoReplayedByTheMobileQueueIsStoredOnce() throws Exception {
        UUID photo = id(2);
        UUID photoId = ma.emsi.tbiblmakina.common.domain.UuidV7.generate();
        transition(technician, workOrderId, "IN_PROGRESS").andExpect(status().isOk());

        for (int i = 0; i < 2; i++) {
            mvc.perform(multipart("/api/work-orders/" + workOrderId + "/tasks/" + photo + "/photo")
                            .file(new MockMultipartFile("file", "filtre.png", "image/png", PNG))
                            .param("id", photoId.toString())
                            .header("Authorization", bearer(technician)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.done").value(true))
                    .andExpect(jsonPath("$.photo.id").value(photoId.toString()));
        }
        JsonNode attachments = json(mvc.perform(get("/api/work-orders/" + workOrderId + "/attachments")
                        .header("Authorization", bearer(technician)))
                .andExpect(status().isOk()).andReturn());
        assertThat(attachments.size()).isEqualTo(1);
    }

    private UUID id(int position) {
        return UUID.fromString(tasks.get(position).get("id").asText());
    }

    private JsonNode tasks(User user) throws Exception {
        return json(mvc.perform(get("/api/work-orders/" + workOrderId + "/tasks").header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn());
    }

    private ResultActions updateTask(User user, UUID taskId, Map<String, Object> values) throws Exception {
        long version = 0;
        for (JsonNode t : tasks(manager)) {
            if (t.get("id").asText().equals(taskId.toString())) {
                version = t.get("version").asLong();
            }
        }
        Map<String, Object> body = new HashMap<>(values);
        body.put("version", version);
        return mvc.perform(put("/api/work-orders/" + workOrderId + "/tasks/" + taskId)
                .header("Authorization", bearer(user)).contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    private ResultActions taskWorkRequest(User user, UUID taskId, Map<String, Object> body) throws Exception {
        return mvc.perform(post("/api/work-orders/" + workOrderId + "/tasks/" + taskId + "/work-request")
                .header("Authorization", bearer(user)).contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }
}
