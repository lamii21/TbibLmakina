package ma.emsi.tbiblmakina.intervention.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** EI-07 : sur un équipement de criticité A, pas de démarrage sans check-list de consignation + photo. */
class LockoutIT extends InterventionTestSupport {

    private User manager;
    private User technician;

    @BeforeEach
    void setUp() {
        manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
    }

    @Test
    void criticalEquipmentCannotStartBeforeLockoutWithPhoto() throws Exception {
        UUID wo = plannedWorkOrder(manager, equipment(manager, "A"), null, technician);

        transition(technician, wo, "IN_PROGRESS")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("LOCKOUT_REQUIRED"))
                .andExpect(jsonPath("$.checkedSteps").value(0))
                .andExpect(jsonPath("$.proofPhoto").value(false));

        JsonNode lockout = json(mvc.perform(get("/api/work-orders/" + wo + "/lockout")
                        .header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.required").value(true))
                .andExpect(jsonPath("$.completed").value(false))
                .andReturn());
        assertThat(lockout.get("steps").size()).isGreaterThanOrEqualTo(5);

        for (JsonNode step : lockout.get("steps")) {
            mvc.perform(put("/api/work-orders/" + wo + "/lockout/steps/" + step.get("id").asText())
                            .header("Authorization", bearer(technician)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"checked\":true}"))
                    .andExpect(status().isOk());
        }
        // Toutes les étapes cochées mais pas de photo : refusé.
        mvc.perform(post("/api/work-orders/" + wo + "/lockout/complete").header("Authorization", bearer(technician)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("LOCKOUT_INCOMPLETE"))
                .andExpect(jsonPath("$.uncheckedSteps").value(0))
                .andExpect(jsonPath("$.proofPhoto").value(false));
        transition(technician, wo, "IN_PROGRESS").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("LOCKOUT_REQUIRED"));

        upload(technician, wo, "LOTO_PROOF").andExpect(status().isCreated());
        mvc.perform(post("/api/work-orders/" + wo + "/lockout/complete").header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.proofPhoto").value(true))
                .andExpect(jsonPath("$.completedBy.id").value(technician.getId().toString()));

        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk());
    }

    @Test
    void uncheckedStepBlocksTheCompletion() throws Exception {
        UUID wo = plannedWorkOrder(manager, equipment(manager, "A"), null, technician);
        upload(technician, wo, "LOTO_PROOF").andExpect(status().isCreated());
        mvc.perform(post("/api/work-orders/" + wo + "/lockout/complete").header("Authorization", bearer(technician)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.proofPhoto").value(true));
    }

    @Test
    void nonCriticalEquipmentIsNotBlocked() throws Exception {
        UUID wo = plannedWorkOrder(manager, equipment(manager, "B"), null, technician);
        mvc.perform(get("/api/work-orders/" + wo + "/lockout").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.required").value(false));
        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk());
    }

    @Test
    void criticalityRaisedAfterCreationIsCheckedAtStart() throws Exception {
        UUID equipmentId = equipment(manager, "C");
        UUID wo = plannedWorkOrder(manager, equipmentId, null, technician);

        JsonNode current = equipmentState(manager, equipmentId);
        Map<String, Object> body = new HashMap<>(equipmentBody(UUID.fromString(current.get("area").get("id").asText()),
                null, current.get("code").asText()));
        body.put("criticality", "A");
        body.put("version", current.get("version").asLong());
        mvc.perform(put("/api/equipment/" + equipmentId).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isOk());

        transition(technician, wo, "IN_PROGRESS").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("LOCKOUT_REQUIRED"));
        mvc.perform(get("/api/work-orders/" + wo + "/lockout").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.required").value(true))
                .andExpect(jsonPath("$.steps.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)));
    }
}
