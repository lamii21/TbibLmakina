package ma.emsi.tbiblmakina.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * EF-33 : réservation à la planification (disponible = physique − réservé), libération à la
 * sortie, à l'annulation et à la clôture, transfert d'urgence par le magasinier, coût de l'OT.
 */
class WorkOrderPartIT extends StockTestSupport {

    private User storekeeper;
    private User manager;
    private User technician;
    private UUID part;
    private UUID workOrder;

    @BeforeEach
    void setUp() throws Exception {
        storekeeper = storekeeper();
        manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
        part = part(storekeeper, "0");
        workOrder = plannedWorkOrderFor(manager, technician);
        receive(storekeeper, part, "10", "50").andExpect(status().isCreated());
    }

    private BigDecimal available() throws Exception {
        return partState(storekeeper, part).get("quantityAvailable").decimalValue();
    }

    @Test
    void reservationLowersTheAvailableStockAndIsLimitedByIt() throws Exception {
        reserve(manager, workOrder, part, "4").andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].quantityReserved").value(4.0))
                .andExpect(jsonPath("$.lines[0].quantityAvailable").value(6.0));
        assertThat(partState(storekeeper, part).get("quantityReserved").decimalValue()).isEqualByComparingTo("4");
        assertThat(partState(storekeeper, part).get("quantityOnHand").decimalValue()).isEqualByComparingTo("10");

        UUID other = plannedWorkOrderFor(manager, technician);
        reserve(manager, other, part, "7").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
        reserve(manager, other, part, "6").andExpect(status().isOk());
        assertThat(available()).isEqualByComparingTo("0");
        reserve(manager, other, part, "1").andExpect(status().isOk());
        assertThat(available()).isEqualByComparingTo("5");
    }

    @Test
    void theStorekeeperSeesWhichOpenWorkOrdersReserveAPart() throws Exception {
        reserve(manager, workOrder, part, "3").andExpect(status().isOk());
        UUID other = plannedWorkOrderFor(manager, technician);
        reserve(manager, other, part, "2").andExpect(status().isOk());
        reserve(manager, other, part, "0").andExpect(status().isOk()); // réservation annulée : absente

        mvc.perform(get("/api/parts/" + part + "/reservations").header("Authorization", bearer(storekeeper)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].workOrderId").value(workOrder.toString()))
                .andExpect(jsonPath("$[0].status").value("PLANNED"))
                .andExpect(jsonPath("$[0].quantityReserved").value(3.0))
                .andExpect(jsonPath("$[0].equipmentCode").isNotEmpty());
        // Un technicien ne voit que ses OT : la liste des OT d'autrui lui est refusée.
        mvc.perform(get("/api/parts/" + part + "/reservations").header("Authorization", bearer(technician)))
                .andExpect(status().isForbidden());
    }

    @Test
    void anIssueConsumesItsOwnReservationButNeverAnotherWorkOrders() throws Exception {
        reserve(manager, workOrder, part, "3").andExpect(status().isOk());
        UUID other = plannedWorkOrderFor(manager, technician);
        reserve(manager, other, part, "6").andExpect(status().isOk());
        // Disponible 1 : l'autre OT ne peut sortir que 1 de plus que sa propre réservation.
        issue(storekeeper, other, part, "8", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
                .andExpect(jsonPath("$.reservedForWorkOrder").value(6.0));
        issue(technician, workOrder, part, "2", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.part.quantityReserved").value(7.0))
                .andExpect(jsonPath("$.part.quantityAvailable").value(1.0));
        mvc.perform(get("/api/work-orders/" + workOrder + "/parts").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.lines[0].quantityReserved").value(1.0))
                .andExpect(jsonPath("$.lines[0].quantityIssued").value(2.0));
    }

    @Test
    void cancellingAWorkOrderReleasesItsReservations() throws Exception {
        reserve(manager, workOrder, part, "4").andExpect(status().isOk());
        transition(manager, workOrder, "CANCELLED", Map.of("comment", "Doublon")).andExpect(status().isOk());
        assertThat(available()).isEqualByComparingTo("10");
        assertThat(jdbc.queryForObject("SELECT quantity_reserved FROM work_order_parts WHERE work_order_id = ?",
                BigDecimal.class, workOrder)).isEqualByComparingTo("0");
        reserve(manager, workOrder, part, "1").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_NOT_OPEN"));
    }

    @Test
    void closingAWorkOrderReleasesWhatWasReservedButNotIssued() throws Exception {
        reserve(technician, workOrder, part, "3").andExpect(status().isOk());
        issue(technician, workOrder, part, "1", null).andExpect(status().isCreated());
        assertThat(available()).isEqualByComparingTo("7");
        runToClosed(manager, technician, workOrder);
        assertThat(available()).isEqualByComparingTo("9");
        assertThat(partState(storekeeper, part).get("quantityReserved").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void reservationRightsFollowTheWorkOrderRules() throws Exception {
        reserve(createUser(RoleCode.TECHNICIAN), workOrder, part, "1").andExpect(status().isNotFound());
        reserve(createUser(RoleCode.MANAGEMENT), workOrder, part, "1").andExpect(status().isForbidden());
        reserve(technician, workOrder, part, "1").andExpect(status().isOk());
        reserve(storekeeper, workOrder, part, "2").andExpect(status().isOk());
    }

    @Test
    void storekeeperTransfersAReservationInAnEmergencyWithAReasonAndTheManagerIsNotified() throws Exception {
        reserve(manager, workOrder, part, "8").andExpect(status().isOk());
        UUID urgent = plannedWorkOrderFor(manager, technician);
        Map<String, Object> body = new HashMap<>();
        body.put("fromWorkOrderId", workOrder);
        body.put("quantity", 3);
        body.put("reason", "Presse critique à l'arrêt, priorité à l'OT urgent");

        String path = "/api/work-orders/" + urgent + "/parts/" + part + "/reservation/transfer";
        mvc.perform(post(path).header("Authorization", bearer(technician)).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(body))).andExpect(status().isForbidden());
        mvc.perform(post(path).header("Authorization", bearer(storekeeper)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("fromWorkOrderId", workOrder, "quantity", 3))))
                .andExpect(status().isBadRequest());
        body.put("quantity", 9);
        mvc.perform(post(path).header("Authorization", bearer(storekeeper)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_RESERVATION"));
        body.put("quantity", 3);
        mvc.perform(post(path).header("Authorization", bearer(storekeeper)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].quantityReserved").value(3.0));

        mvc.perform(get("/api/work-orders/" + workOrder + "/parts").header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.lines[0].quantityReserved").value(5.0));
        assertThat(available()).isEqualByComparingTo("2");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM notifications WHERE recipient_id = ? AND type = 'WORK_ORDER_RESERVATION_TRANSFERRED'
                  AND entity_id = ?""", Integer.class, manager.getId(), workOrder)).isEqualTo(1);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM audit_log WHERE entity_type = 'WorkOrderPart' AND entity_id = ?
                  AND changes ->> 'reason' = 'Presse critique à l''arrêt, priorité à l''OT urgent'""",
                Integer.class, urgent)).isEqualTo(1);
    }

    @Test
    void partsCostReachesTheWorkOrderForCostReadersOnly() throws Exception {
        issue(technician, workOrder, part, "2", null).andExpect(status().isCreated());
        receive(storekeeper, part, "2", "80").andExpect(status().isCreated()); // PMP (8×50 + 2×80) / 10 = 56
        issue(storekeeper, workOrder, part, "1", null).andExpect(status().isCreated());
        giveBack(technician, workOrder, part, "1").andExpect(status().isCreated()); // au coût moyen des sorties : 52
        mvc.perform(get("/api/work-orders/" + workOrder).header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.partsCost").value(104.0));
        mvc.perform(get("/api/work-orders/" + workOrder).header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.partsCost").value(nullValue()));
        mvc.perform(get("/api/work-orders/" + workOrder + "/parts").header("Authorization", bearer(storekeeper)))
                .andExpect(jsonPath("$.partsCost").value(104.0))
                .andExpect(jsonPath("$.movements", hasSize(3)))
                .andExpect(jsonPath("$.can.transfer").value(true));
        mvc.perform(get("/api/work-orders/" + workOrder + "/parts").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.partsCost").value(nullValue()))
                .andExpect(jsonPath("$.movements[0].unitCost").value(nullValue()))
                .andExpect(jsonPath("$.can.issue").value(true))
                .andExpect(jsonPath("$.can.transfer").value(false));
        mvc.perform(get("/api/equipment/" + jdbc.queryForObject("SELECT equipment_id FROM work_orders WHERE id = ?",
                        UUID.class, workOrder) + "/history").header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$.totals.partsCost").value(104.0));
    }
}
