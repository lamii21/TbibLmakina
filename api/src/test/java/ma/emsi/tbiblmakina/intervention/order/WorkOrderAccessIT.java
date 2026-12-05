package ma.emsi.tbiblmakina.intervention.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Règle « les siens » (§3.1) : un technicien ne voit et ne modifie que les OT qui lui sont
 * affectés ; RBAC des nouveaux endpoints (ENF-21).
 */
class WorkOrderAccessIT extends InterventionTestSupport {

    private static final UUID ANY = UUID.fromString("01936a00-0000-7000-8000-00000000eeee");

    private User manager;
    private User assigned;
    private User other;
    private UUID wo;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        assigned = createUser(RoleCode.TECHNICIAN);
        other = createUser(RoleCode.TECHNICIAN);
        wo = plannedWorkOrder(manager, equipment(manager, "B"), null, assigned);
    }

    @Test
    void technicianCannotReadOrModifyAWorkOrderAssignedToSomeoneElse() throws Exception {
        mvc.perform(get("/api/work-orders/" + wo).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        transition(other, wo, "IN_PROGRESS").andExpect(status().isNotFound());
        labor(other, wo, Instant.now().minus(1, ChronoUnit.HOURS), Instant.now()).andExpect(status().isNotFound());
        upload(other, wo, "PHOTO_BEFORE").andExpect(status().isNotFound());
        mvc.perform(get("/api/work-orders/" + wo + "/lockout").header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/work-orders/" + wo + "/report").header("Authorization", bearer(other))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"actionReport\":\"x\",\"version\":0}"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/work-orders?size=100").header("Authorization", bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == '" + wo + "')]").isEmpty());
    }

    @Test
    void assignedTechnicianSeesAndExecutesHisWorkOrder() throws Exception {
        mvc.perform(get("/api/work-orders?size=100").header("Authorization", bearer(assigned)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(org.hamcrest.Matchers.hasItem(wo.toString())))
                .andExpect(jsonPath("$.content[?(@.id == '" + wo + "')].allowedTransitions[0]").value("IN_PROGRESS"));
        transition(assigned, wo, "IN_PROGRESS").andExpect(status().isOk());
        labor(assigned, wo, Instant.now().minus(1, ChronoUnit.HOURS), Instant.now().minus(5, ChronoUnit.MINUTES))
                .andExpect(status().isOk());
        // Il ne peut pas saisir le temps d'un autre technicien.
        mvc.perform(post("/api/work-orders/" + wo + "/labor").header("Authorization", bearer(assigned))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("technicianId", other.getId(),
                                "startedAt", Instant.now().minus(2, ChronoUnit.HOURS),
                                "finishedAt", Instant.now().minus(1, ChronoUnit.HOURS)))))
                .andExpect(status().isForbidden());
    }

    @Test
    void technicianCannotPlanCancelOrClose() throws Exception {
        transition(assigned, wo, "CANCELLED", Map.of("comment", "x")).andExpect(status().isForbidden());
    }

    @Test
    void storekeeperReadsButCannotChangeStatus() throws Exception {
        User storekeeper = createUser(RoleCode.STOREKEEPER);
        mvc.perform(get("/api/work-orders/" + wo).header("Authorization", bearer(storekeeper)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.allowedTransitions").isEmpty())
                .andExpect(jsonPath("$.externalCost").doesNotExist());
        transition(storekeeper, wo, "IN_PROGRESS").andExpect(status().isForbidden());
    }

    static Stream<Arguments> forbidden() {
        String woBody = "{\"equipmentId\":\"" + ANY + "\",\"type\":\"CORRECTIVE\",\"title\":\"T\"}";
        String version = "{\"version\":0}";
        List<Arguments> args = new ArrayList<>();
        for (RoleCode role : List.of(RoleCode.OPERATOR, RoleCode.ADMIN, RoleCode.MANAGEMENT, RoleCode.STOREKEEPER,
                RoleCode.TECHNICIAN)) {
            args.add(Arguments.of(role, post("/api/work-orders").contentType(MediaType.APPLICATION_JSON).content(woBody)));
            args.add(Arguments.of(role, put("/api/work-orders/" + ANY + "/assignments")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"technicianIds\":[],\"version\":0}")));
            args.add(Arguments.of(role, post("/api/work-requests/" + ANY + "/reject")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"r\",\"version\":0}")));
            args.add(Arguments.of(role, post("/api/work-requests/" + ANY + "/convert")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"CORRECTIVE\",\"version\":0}")));
            args.add(Arguments.of(role, post("/api/work-requests/" + ANY + "/accept")
                    .contentType(MediaType.APPLICATION_JSON).content(version)));
        }
        for (RoleCode role : List.of(RoleCode.OPERATOR, RoleCode.ADMIN, RoleCode.MANAGEMENT, RoleCode.STOREKEEPER)) {
            args.add(Arguments.of(role, post("/api/work-orders/" + ANY + "/labor/start")));
            args.add(Arguments.of(role, post("/api/work-orders/" + ANY + "/lockout/complete")));
        }
        args.add(Arguments.of(RoleCode.OPERATOR, get("/api/work-orders")));
        args.add(Arguments.of(RoleCode.OPERATOR, get("/api/work-orders/workload?from=2026-12-01&to=2026-12-07")));
        args.add(Arguments.of(RoleCode.TECHNICIAN, get("/api/work-orders/workload?from=2026-12-01&to=2026-12-07")));
        args.add(Arguments.of(RoleCode.OPERATOR, get("/api/technicians")));
        args.add(Arguments.of(RoleCode.STOREKEEPER, get("/api/work-requests")));
        args.add(Arguments.of(RoleCode.STOREKEEPER, post("/api/work-requests").contentType(MediaType.APPLICATION_JSON)
                .content("{\"equipmentId\":\"" + ANY + "\",\"description\":\"d\",\"equipmentStopped\":false}")));
        args.add(Arguments.of(RoleCode.MANAGEMENT, post("/api/work-requests").contentType(MediaType.APPLICATION_JSON)
                .content("{\"equipmentId\":\"" + ANY + "\",\"description\":\"d\",\"equipmentStopped\":false}")));
        return args.stream();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("forbidden")
    void forbiddenEndpoints(RoleCode role, MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request.header("Authorization", bearer(createUser(role))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void anonymousGets401() throws Exception {
        mvc.perform(get("/api/work-orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/work-requests")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notifications/unread-count")).andExpect(status().isUnauthorized());
    }
}
