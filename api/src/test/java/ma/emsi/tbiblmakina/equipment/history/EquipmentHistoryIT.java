package ma.emsi.tbiblmakina.equipment.history;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.equipment.EquipmentTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * EF-05 : la timeline agrège déjà les tables DI/OT/stock (alimentées ici en SQL, en attendant
 * les modules Interventions et Stock) et applique les règles « les siens / les siennes ».
 */
class EquipmentHistoryIT extends EquipmentTestSupport {

    @Autowired
    JdbcTemplate jdbc;

    private User manager;
    private User operator;
    private User otherOperator;
    private User technician;
    private UUID equipmentId;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        operator = createUser(RoleCode.OPERATOR);
        otherOperator = createUser(RoleCode.OPERATOR);
        technician = createUser(RoleCode.TECHNICIAN);
        equipmentId = createEquipment(manager, createPlant().line1().getId(), null, uniqueCode("HIS"));

        UUID ownRequest = insertWorkRequest(operator, "Fuite d'huile sur le vérin", "2026-11-10T07:30:00Z");
        insertWorkRequest(otherOperator, "Bruit anormal", "2026-11-12T07:30:00Z");

        // OT 1 : affecté au technicien ; 2 h de main-d'œuvre à 150 MAD/h, 2 pièces à 80 MAD, 500 MAD externes.
        UUID assigned = insertWorkOrder(ownRequest, "Remplacement du joint", "2026-11-10T09:00:00Z", 500);
        jdbc.update("INSERT INTO work_order_assignments (id, work_order_id, technician_id) VALUES (?, ?, ?)",
                UuidV7.generate(), assigned, technician.getId());
        jdbc.update("""
                INSERT INTO work_order_labor (id, work_order_id, technician_id, started_at, finished_at, hourly_rate)
                VALUES (?, ?, ?, ?, ?, 150)""", UuidV7.generate(), assigned, technician.getId(),
                ts("2026-11-10T09:00:00Z"), ts("2026-11-10T11:00:00Z"));
        UUID part = UuidV7.generate();
        jdbc.update("INSERT INTO parts (id, reference, name, average_unit_cost) VALUES (?, ?, 'Joint de vérin', 80)",
                part, "J-" + part.toString().substring(24));
        jdbc.update("""
                INSERT INTO stock_movements (id, part_id, type, quantity, unit_cost, work_order_id, performed_by, occurred_at)
                VALUES (?, ?, 'ISSUE', 2, 80, ?, ?, ?)""", UuidV7.generate(), part, assigned, technician.getId(),
                ts("2026-11-10T09:30:00Z"));

        // OT 2 : non affecté au technicien.
        insertWorkOrder(null, "Contrôle des capteurs", "2026-11-20T09:00:00Z", 0);
    }

    @Test
    void managerSeesEverythingWithCosts() throws Exception {
        mvc.perform(get("/api/equipment/" + equipmentId + "/history").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events", hasSize(5)))
                .andExpect(jsonPath("$.events[0].title").value("Contrôle des capteurs"))
                .andExpect(jsonPath("$.events[?(@.type == 'PART_CONSUMPTION')].cost").value(160.0))
                .andExpect(jsonPath("$.events[?(@.title == 'Remplacement du joint')].cost").value(960.0))
                .andExpect(jsonPath("$.totals.workRequests").value(2))
                .andExpect(jsonPath("$.totals.workOrders").value(2))
                .andExpect(jsonPath("$.totals.laborCost").value(300.0))
                .andExpect(jsonPath("$.totals.partsCost").value(160.0))
                .andExpect(jsonPath("$.totals.externalCost").value(500.0))
                .andExpect(jsonPath("$.totals.totalCost").value(960.0));
    }

    @Test
    void periodFilterKeepsOnlyEventsInRange() throws Exception {
        mvc.perform(get("/api/equipment/" + equipmentId + "/history")
                        .param("from", "2026-11-15T00:00:00Z").param("to", "2026-12-01T00:00:00Z")
                        .header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.events", hasSize(1)))
                .andExpect(jsonPath("$.events[0].type").value("WORK_ORDER"));
    }

    @Test
    void technicianSeesOnlyAssignedWorkOrdersAndNoCosts() throws Exception {
        mvc.perform(get("/api/equipment/" + equipmentId + "/history").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.totals.workOrders").value(1))
                .andExpect(jsonPath("$.totals.workRequests").value(2)) // WORK_REQUEST_READ_ALL (§3.1)
                .andExpect(jsonPath("$.events[?(@.title == 'Contrôle des capteurs')]").isEmpty())
                .andExpect(jsonPath("$.totals.totalCost", nullValue()))
                .andExpect(jsonPath("$.events[?(@.cost != null)]").isEmpty());
    }

    @Test
    void operatorSeesOnlyOwnWorkRequestsAndNoWorkOrders() throws Exception {
        mvc.perform(get("/api/equipment/" + equipmentId + "/history").header("Authorization", bearer(operator)))
                .andExpect(jsonPath("$.events", hasSize(1)))
                .andExpect(jsonPath("$.events[0].type").value("WORK_REQUEST"))
                .andExpect(jsonPath("$.events[0].title").value("Fuite d'huile sur le vérin"))
                .andExpect(jsonPath("$.totals.workOrders").value(0));
    }

    private UUID insertWorkRequest(User requester, String description, String observedAt) {
        UUID id = UuidV7.generate();
        jdbc.update("""
                INSERT INTO work_requests (id, number, equipment_id, requested_by, description, observed_at)
                VALUES (?, ?, ?, ?, ?, ?)""", id, "DI-" + id.toString().substring(24), equipmentId, requester.getId(),
                description, ts(observedAt));
        return id;
    }

    private UUID insertWorkOrder(UUID requestId, String title, String actualStart, int externalCost) {
        UUID id = UuidV7.generate();
        jdbc.update("""
                INSERT INTO work_orders (id, number, equipment_id, work_request_id, type, title, actual_start,
                                         external_cost, created_by)
                VALUES (?, ?, ?, ?, 'CORRECTIVE', ?, ?, ?, ?)""", id, "OT-" + id.toString().substring(24),
                equipmentId, requestId, title, ts(actualStart), externalCost, manager.getId());
        return id;
    }

    private static Timestamp ts(String instant) {
        return Timestamp.from(Instant.parse(instant));
    }
}
