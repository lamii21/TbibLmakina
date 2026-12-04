package ma.emsi.tbiblmakina.intervention.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Cycle complet d'une intervention (EF-10 à EF-16, ADR 0009) : DI machine arrêtée → OT → exécution
 * → DONE (remise en marche) → clôture ; calcul du temps d'arrêt ; réouverture ; annulation.
 */
class WorkOrderLifecycleIT extends InterventionTestSupport {

    private User manager;
    private User operator;
    private User technician;
    private UUID equipmentId;
    private UUID cause;
    private UUID remedy;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        operator = createUser(RoleCode.OPERATOR);
        technician = createUser(RoleCode.TECHNICIAN);
        equipmentId = equipment(manager, "B");
        cause = failureCode(FailureCodeType.CAUSE);
        remedy = failureCode(FailureCodeType.REMEDY);
    }

    @Test
    void fullCycleFromStoppedMachineToClosure() throws Exception {
        Instant observedAt = Instant.now().minus(3, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        JsonNode request = workRequest(operator, equipmentId, true, observedAt);
        UUID wo = convert(manager, request, technician);
        assertThat(equipmentStatus(equipmentId)).isEqualTo("DOWN");

        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk())
                .andExpect(jsonPath("$.actualStart").isNotEmpty());
        assertThat(equipmentStatus(equipmentId)).isEqualTo("UNDER_MAINTENANCE");

        transition(technician, wo, "WAITING_PARTS", Map.of("comment", "Joint en commande")).andExpect(status().isOk());
        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk());

        // DONE exige le rapport, les temps, puis l'heure de remise en marche.
        transition(technician, wo, "DONE").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("REPORT_INCOMPLETE"));
        report(technician, wo, cause, remedy);
        transition(technician, wo, "DONE").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("LABOR_REQUIRED"));
        labor(technician, wo, observedAt.plus(30, ChronoUnit.MINUTES), observedAt.plus(2, ChronoUnit.HOURS))
                .andExpect(status().isOk());
        transition(technician, wo, "DONE").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("RESTART_TIME_REQUIRED"));
        transition(technician, wo, "DONE", Map.of("machineRestartedAt", observedAt.minus(1, ChronoUnit.MINUTES)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_TIME_RANGE"));

        Instant restartedAt = observedAt.plus(135, ChronoUnit.MINUTES);
        transition(technician, wo, "DONE", Map.of("machineRestartedAt", restartedAt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("DONE"))
                .andExpect(jsonPath("$.summary.downtimeEnd").value(restartedAt.toString()))
                .andExpect(jsonPath("$.downtimeMinutes").value(135))
                .andExpect(jsonPath("$.totalLaborMinutes").value(90));
        // L'équipement repasse en marche dès DONE : la clôture ne fait que valider le rapport.
        assertThat(equipmentStatus(equipmentId)).isEqualTo("RUNNING");

        transition(technician, wo, "CLOSED").andExpect(status().isForbidden());
        transition(manager, wo, "CLOSED").andExpect(status().isOk())
                .andExpect(jsonPath("$.closedBy.id").value(manager.getId().toString()))
                .andExpect(jsonPath("$.closedAt").isNotEmpty());

        JsonNode detail = workOrder(manager, wo);
        List<String> timeline = new ArrayList<>();
        detail.get("statusHistory").forEach(h -> timeline.add(h.get("toStatus").asText()));
        assertThat(timeline).containsExactly("NEW", "PLANNED", "IN_PROGRESS", "WAITING_PARTS", "IN_PROGRESS", "DONE",
                "CLOSED");
        assertThat(detail.get("statusHistory").get(3).get("comment").asText()).isEqualTo("Joint en commande");
        assertThat(detail.get("statusHistory").get(2).get("changedBy").get("id").asText())
                .isEqualTo(technician.getId().toString());

        // EF-05 : l'historique de l'équipement (phase 2) contient maintenant la DI et l'OT.
        mvc.perform(get("/api/equipment/" + equipmentId + "/history").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.workRequests").value(1))
                .andExpect(jsonPath("$.totals.workOrders").value(1))
                .andExpect(jsonPath("$.events[?(@.type == 'WORK_ORDER')].status").value("CLOSED"));

        // Un OT clôturé n'est plus modifiable.
        transition(manager, wo, "IN_PROGRESS", Map.of("comment", "x")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void machineNotStoppedMeansNoDowntimeAtAll() throws Exception {
        JsonNode request = workRequest(operator, equipmentId, false, Instant.now().minus(1, ChronoUnit.HOURS));
        UUID wo = convert(manager, request, technician);
        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk());
        assertThat(equipmentStatus(equipmentId)).isEqualTo("RUNNING");
        report(technician, wo, cause, remedy);
        labor(technician, wo, Instant.now().minus(50, ChronoUnit.MINUTES), Instant.now().minus(10, ChronoUnit.MINUTES))
                .andExpect(status().isOk());

        transition(technician, wo, "DONE").andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.downtimeStart").doesNotExist())
                .andExpect(jsonPath("$.summary.downtimeEnd").doesNotExist())
                .andExpect(jsonPath("$.downtimeMinutes").doesNotExist());
    }

    @Test
    void reopeningWithMachineStoppedAgainClearsTheEndAndPutsTheMachineDown() throws Exception {
        UUID wo = doneWorkOrderWithDowntime();
        transition(technician, wo, "IN_PROGRESS", Map.of("comment", "Fuite revenue")).andExpect(status().isForbidden());
        transition(manager, wo, "IN_PROGRESS").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("COMMENT_REQUIRED"));

        transition(manager, wo, "IN_PROGRESS", Map.of("comment", "Fuite revenue", "machineStoppedAgain", true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.summary.downtimeStart").isNotEmpty())
                .andExpect(jsonPath("$.summary.downtimeEnd").doesNotExist())
                .andExpect(jsonPath("$.actualEnd").doesNotExist());
        assertThat(equipmentStatus(equipmentId)).isEqualTo("DOWN");
    }

    @Test
    void reopeningWithoutStoppageKeepsTheDowntimeEnd() throws Exception {
        UUID wo = doneWorkOrderWithDowntime();
        String end = workOrder(manager, wo).get("summary").get("downtimeEnd").asText();

        transition(manager, wo, "IN_PROGRESS", Map.of("comment", "Rapport incomplet", "machineStoppedAgain", false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.downtimeEnd").value(end));
        assertThat(equipmentStatus(equipmentId)).isEqualTo("RUNNING");
    }

    @Test
    void restartTimeCanBeCorrectedUntilClosure() throws Exception {
        UUID wo = doneWorkOrderWithDowntime();
        JsonNode summary = workOrder(manager, wo).get("summary");
        Instant start = Instant.parse(summary.get("downtimeStart").asText());
        Instant corrected = start.plus(100, ChronoUnit.MINUTES);

        mvc.perform(put("/api/work-orders/" + wo + "/downtime").header("Authorization", bearer(technician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("downtimeStart", start, "downtimeEnd", corrected,
                                "version", summary.get("version").asLong()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downtimeMinutes").value(100));

        transition(manager, wo, "CLOSED").andExpect(status().isOk());
        mvc.perform(put("/api/work-orders/" + wo + "/downtime").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("downtimeStart", start, "downtimeEnd", corrected,
                                "version", version(manager, wo)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_NOT_EDITABLE"));
    }

    @Test
    void cancellationClosesAnOpenDowntimeAndRestoresTheMachine() throws Exception {
        UUID wo = plannedWorkOrder(manager, equipmentId, Instant.now().minus(20, ChronoUnit.MINUTES), technician);
        assertThat(equipmentStatus(equipmentId)).isEqualTo("DOWN");

        transition(manager, wo, "CANCELLED").andExpect(status().isUnprocessableEntity());
        transition(manager, wo, "CANCELLED", Map.of("comment", "Fausse alerte")).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.downtimeEnd").isNotEmpty());
        assertThat(equipmentStatus(equipmentId)).isEqualTo("RUNNING");
    }

    @Test
    void invalidTransitionsAreRejectedWith409() throws Exception {
        UUID wo = plannedWorkOrder(manager, equipmentId, null, technician);
        transition(manager, wo, "DONE").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"))
                .andExpect(jsonPath("$.from").value("PLANNED"));
        transition(manager, wo, "CLOSED").andExpect(status().isConflict());
        transition(manager, wo, "NEW").andExpect(status().isConflict());
    }

    @Test
    void staleVersionIsAConcurrentModification() throws Exception {
        UUID wo = plannedWorkOrder(manager, equipmentId, null, technician);
        long stale = version(manager, wo) - 1;
        transition(technician, wo, "IN_PROGRESS", Map.of("version", stale))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
    }

    @Test
    void planningRequiresATechnicianAndADate() throws Exception {
        UUID wo = UUID.fromString(json(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/work-orders").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("equipmentId", equipmentId, "type", "IMPROVEMENT", "title", "Capot"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.summary.status").value("NEW"))
                .andReturn()).get("summary").get("id").asText());
        transition(manager, wo, "PLANNED").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("ASSIGNEE_REQUIRED"));
    }

    @Test
    void preventiveTypeIsReservedToPreventivePlans() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/work-orders")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("equipmentId", equipmentId, "type", "PREVENTIVE", "title", "Vidange"))))
                .andExpect(status().isBadRequest());
    }

    /** OT terminé (DONE) avec un arrêt de 60 min. */
    private UUID doneWorkOrderWithDowntime() throws Exception {
        Instant stoppedAt = Instant.now().minus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        UUID wo = plannedWorkOrder(manager, equipmentId, stoppedAt, technician);
        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk());
        report(technician, wo, cause, remedy);
        labor(technician, wo, stoppedAt.plus(10, ChronoUnit.MINUTES), stoppedAt.plus(50, ChronoUnit.MINUTES))
                .andExpect(status().isOk());
        transition(technician, wo, "DONE", Map.of("machineRestartedAt", stoppedAt.plus(60, ChronoUnit.MINUTES)))
                .andExpect(status().isOk());
        assertThat(equipmentStatus(equipmentId)).isEqualTo("RUNNING");
        return wo;
    }

    private String equipmentStatus(UUID equipment) throws Exception {
        return equipmentState(manager, equipment).get("status").asText();
    }
}
