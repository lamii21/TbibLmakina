package ma.emsi.tbiblmakina.intervention.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** EF-13, EF-17 (affectation, charge, planning) et notifications internes (EF-11, EF-13). */
class PlanningAndNotificationIT extends InterventionTestSupport {

    private User manager;
    private User technician;
    private UUID equipmentId;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
        equipmentId = equipment(manager, "B");
    }

    @Test
    void schedulingANewWorkOrderPlansItAndNotifiesTheTechnician() throws Exception {
        UUID wo = UUID.fromString(json(mvc.perform(post("/api/work-orders").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("equipmentId", equipmentId, "type", "INSPECTION", "title", "Ronde",
                                "estimatedMinutes", 45))))
                .andExpect(status().isCreated()).andReturn()).get("summary").get("id").asText());
        long unreadBefore = unread(technician);

        Instant slot = LocalDate.of(2027, 1, 12).atTime(9, 0).atZone(ZoneId.of("Africa/Casablanca")).toInstant();
        mvc.perform(put("/api/work-orders/" + wo + "/schedule").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("plannedStart", slot, "technicianIds", List.of(technician.getId()),
                                "version", version(manager, wo)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("PLANNED"))
                .andExpect(jsonPath("$.summary.assignees[0].id").value(technician.getId().toString()))
                .andExpect(jsonPath("$.summary.assignees[0].lead").value(true));

        assertThat(unread(technician)).isEqualTo(unreadBefore + 1);
        JsonNode notification = json(mvc.perform(get("/api/notifications?unreadOnly=true")
                .header("Authorization", bearer(technician))).andReturn()).get("content").get(0);
        assertThat(notification.get("type").asText()).isEqualTo("WORK_ORDER_ASSIGNED");
        assertThat(notification.get("entityId").asText()).isEqualTo(wo.toString());

        // Charge du technicien ce jour-là.
        mvc.perform(get("/api/work-orders/workload?from=2027-01-11&to=2027-01-17").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zone").value("Africa/Casablanca"))
                .andExpect(jsonPath("$.technicians[?(@.id == '" + technician.getId() + "')].days[0].date")
                        .value("2027-01-12"))
                .andExpect(jsonPath("$.technicians[?(@.id == '" + technician.getId() + "')].days[0].plannedMinutes")
                        .value(45));

        // Une nouvelle affectation incrémente la version (verrouillage optimiste du planning).
        long before = version(manager, wo);
        User second = createUser(RoleCode.TECHNICIAN);
        mvc.perform(put("/api/work-orders/" + wo + "/assignments").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("technicianIds", List.of(technician.getId(), second.getId()),
                                "leadTechnicianId", second.getId(), "version", before))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.assignees.length()").value(2))
                .andExpect(jsonPath("$.summary.assignees[0].id").value(second.getId().toString()));
        assertThat(version(manager, wo)).isGreaterThan(before);
    }

    @Test
    void onlyActiveTechniciansCanBeAssigned() throws Exception {
        User operator = createUser(RoleCode.OPERATOR);
        UUID wo = plannedWorkOrder(manager, equipmentId, null, technician);
        mvc.perform(put("/api/work-orders/" + wo + "/assignments").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("technicianIds", List.of(operator.getId()), "version", version(manager, wo)))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_ASSIGNEE"));
    }

    @Test
    void workloadPeriodIsBounded() throws Exception {
        mvc.perform(get("/api/work-orders/workload?from=2027-01-01&to=2027-06-01").header("Authorization", bearer(manager)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void newWorkRequestNotifiesManagersOfTheSiteAndTheyCanMarkItRead() throws Exception {
        User operator = createUser(RoleCode.OPERATOR);
        long before = unread(manager);
        JsonNode request = workRequest(operator, equipmentId, true, Instant.now());
        assertThat(unread(manager)).isEqualTo(before + 1);

        JsonNode notification = json(mvc.perform(get("/api/notifications?unreadOnly=true")
                .header("Authorization", bearer(manager))).andReturn()).get("content").get(0);
        assertThat(notification.get("type").asText()).isEqualTo("WORK_REQUEST_CREATED");
        assertThat(notification.get("payload").get("number").asText()).isEqualTo(request.get("number").asText());
        assertThat(notification.get("payload").get("equipmentStopped").asBoolean()).isTrue();

        // Un autre utilisateur ne peut pas la marquer lue.
        mvc.perform(post("/api/notifications/" + notification.get("id").asText() + "/read")
                        .header("Authorization", bearer(technician)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/notifications/" + notification.get("id").asText() + "/read")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").isNotEmpty());
        assertThat(unread(manager)).isEqualTo(before);

        workRequest(operator, equipmentId, false, Instant.now());
        mvc.perform(post("/api/notifications/read-all").header("Authorization", bearer(manager)))
                .andExpect(status().isOk());
        assertThat(unread(manager)).isZero();
        // L'opérateur ne reçoit pas de notification pour sa propre DI.
        assertThat(unread(operator)).isZero();
    }

    @Test
    void techniciansListIsAvailableToTheManager() throws Exception {
        mvc.perform(get("/api/technicians").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + technician.getId() + "')]").isNotEmpty());
    }

    private long unread(User user) throws Exception {
        return json(mvc.perform(get("/api/notifications/unread-count").header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn()).get("count").asLong();
    }
}
