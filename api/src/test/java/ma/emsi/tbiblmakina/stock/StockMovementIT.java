package ma.emsi.tbiblmakina.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * EF-31, EF-34, ADR 0004 et 0013 : stock calculé à partir des mouvements, PMP, sortie liée à un
 * OT et limitée au disponible même sous accès concurrent, retour, inventaire, idempotence, droits.
 */
class StockMovementIT extends StockTestSupport {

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
    }

    @Test
    void stockAndWeightedAverageCostFollowTheMovements() throws Exception {
        receive(storekeeper, part, "10", "100").andExpect(status().isCreated())
                .andExpect(jsonPath("$.part.averageUnitCost").value(100.0));
        receive(storekeeper, part, "10", "130").andExpect(status().isCreated())
                .andExpect(jsonPath("$.part.quantityOnHand").value(20.0))
                .andExpect(jsonPath("$.part.averageUnitCost").value(115.0));

        issue(technician, workOrder, part, "5", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.movement.type").value("ISSUE"))
                .andExpect(jsonPath("$.movement.unitCost").value(115.0))
                .andExpect(jsonPath("$.movement.value").value(-575.0))
                .andExpect(jsonPath("$.part.quantityOnHand").value(15.0));
        giveBack(technician, workOrder, part, "2").andExpect(status().isCreated())
                .andExpect(jsonPath("$.movement.unitCost").value(115.0))
                .andExpect(jsonPath("$.part.quantityOnHand").value(17.0));
        receive(storekeeper, part, "5", "200").andExpect(status().isCreated())
                .andExpect(jsonPath("$.part.averageUnitCost").value(134.3182))
                .andExpect(jsonPath("$.part.quantityOnHand").value(22.0));

        assertThat(ledgerSum(part)).isEqualByComparingTo("22");
        assertThat(jdbc.queryForObject("SELECT quantity_consumed FROM work_order_parts WHERE work_order_id = ? AND part_id = ?",
                BigDecimal.class, workOrder, part)).isEqualByComparingTo("3");
        mvc.perform(get("/api/parts/" + part + "/movements").header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.content[0].type").value("RECEIPT"));
    }

    @Test
    void anIssueNeverMakesTheStockNegative() throws Exception {
        receive(storekeeper, part, "2", "50").andExpect(status().isCreated());
        issue(storekeeper, workOrder, part, "3", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
                .andExpect(jsonPath("$.quantityAvailable").value(2.0));
        assertThat(partState(storekeeper, part).get("quantityOnHand").decimalValue()).isEqualByComparingTo("2");
    }

    @Test
    void anOfflineIssueRefusedOnReplayWarnsTheStorekeepersOnce() throws Exception {
        // ADR 0014 : la pièce a été prise hors ligne, le stock a été consommé entre-temps.
        receive(storekeeper, part, "1", "50").andExpect(status().isCreated());
        transition(technician, workOrder, "IN_PROGRESS").andExpect(status().isOk());
        UUID movementId = UuidV7.generate();
        for (int attempt = 0; attempt < 2; attempt++) {
            mobileIssue(technician, movementId, "2").andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
        }
        // Refus d'une saisie faite au bureau : pas d'écart, l'utilisateur voit l'erreur tout de suite.
        issue(storekeeper, workOrder, part, "5", UuidV7.generate()).andExpect(status().isConflict());

        var discrepancies = notificationsOf(storekeeper, "STOCK_DISCREPANCY");
        assertThat(discrepancies).hasSize(1);
        var payload = discrepancies.get(0).get("payload");
        assertThat(discrepancies.get(0).get("entityType").asText()).isEqualTo("Part");
        assertThat(discrepancies.get(0).get("entityId").asText()).isEqualTo(part.toString());
        assertThat(payload.get("movementId").asText()).isEqualTo(movementId.toString());
        assertThat(payload.get("workOrderId").asText()).isEqualTo(workOrder.toString());
        assertThat(payload.get("workOrderNumber").asText()).startsWith("OT-");
        assertThat(payload.get("requested").decimalValue()).isEqualByComparingTo("2");
        assertThat(payload.get("quantityAvailable").decimalValue()).isEqualByComparingTo("1");
        // Le stock n'a pas bougé : la régularisation se fait par inventaire.
        assertThat(ledgerSum(part)).isEqualByComparingTo("1");
        // Une sortie mobile acceptée ne prévient personne.
        mobileIssue(technician, UuidV7.generate(), "1").andExpect(status().isCreated());
        assertThat(notificationsOf(storekeeper, "STOCK_DISCREPANCY")).hasSize(1);
    }

    private org.springframework.test.web.servlet.ResultActions mobileIssue(User user, UUID movementId, String quantity)
            throws Exception {
        return mvc.perform(post("/api/work-orders/" + workOrder + "/parts/issues")
                .header("Authorization", bearer(user)).header("X-Client", "mobile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("id", movementId, "partId", part, "quantity", new BigDecimal(quantity)))));
    }

    private List<com.fasterxml.jackson.databind.JsonNode> notificationsOf(User user, String type) throws Exception {
        List<com.fasterxml.jackson.databind.JsonNode> result = new ArrayList<>();
        json(mvc.perform(get("/api/notifications?size=100").header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn()).get("content").forEach(n -> {
                    if (type.equals(n.get("type").asText())) {
                        result.add(n);
                    }
                });
        return result;
    }

    @Test
    void concurrentIssuesOnTheLastPartsLetExactlyTheStockThrough() throws Exception {
        receive(storekeeper, part, "3", "40").andExpect(status().isCreated());
        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return issue(storekeeper, workOrder, part, "1", null).andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        int created = 0;
        int conflicts = 0;
        for (Future<Integer> f : results) {
            int code = f.get(60, TimeUnit.SECONDS);
            if (code == 201) {
                created++;
            } else if (code == 409) {
                conflicts++;
            }
        }
        pool.shutdown();
        assertThat(created).isEqualTo(3);
        assertThat(conflicts).isEqualTo(3);
        assertThat(ledgerSum(part)).isEqualByComparingTo("0");
        assertThat(partState(storekeeper, part).get("quantityOnHand").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void aClientIdMakesTheIssueIdempotent() throws Exception {
        receive(storekeeper, part, "5", "10").andExpect(status().isCreated());
        UUID id = UuidV7.generate();
        issue(technician, workOrder, part, "2", id).andExpect(status().isCreated())
                .andExpect(jsonPath("$.replayed").value(false));
        issue(technician, workOrder, part, "2", id).andExpect(status().isOk())
                .andExpect(jsonPath("$.replayed").value(true))
                .andExpect(jsonPath("$.movement.id").value(id.toString()))
                .andExpect(jsonPath("$.part.quantityOnHand").value(3.0));
        assertThat(ledgerSum(part)).isEqualByComparingTo("3");

        UUID otherPart = part(storekeeper, "0");
        receive(storekeeper, otherPart, "5", "10").andExpect(status().isCreated());
        issue(technician, workOrder, otherPart, "1", id).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATA_INTEGRITY_VIOLATION"));
    }

    @Test
    void aTechnicianIssuesOnlyOnHisOwnWorkOrdersAndTheManagerNever() throws Exception {
        receive(storekeeper, part, "5", "10").andExpect(status().isCreated());
        User otherTechnician = createUser(RoleCode.TECHNICIAN);
        issue(otherTechnician, workOrder, part, "1", null).andExpect(status().isNotFound());
        issue(manager, workOrder, part, "1", null).andExpect(status().isForbidden());
        issue(createUser(RoleCode.OPERATOR), workOrder, part, "1", null).andExpect(status().isForbidden());
        issue(technician, workOrder, part, "1", null).andExpect(status().isCreated());
        issue(storekeeper, workOrder, part, "1", null).andExpect(status().isCreated());
        receive(technician, part, "1", "10").andExpect(status().isForbidden());
    }

    @Test
    void returnsAreLimitedToTheNetIssuesOfTheWorkOrder() throws Exception {
        receive(storekeeper, part, "5", "10").andExpect(status().isCreated());
        issue(technician, workOrder, part, "2", null).andExpect(status().isCreated());
        giveBack(technician, workOrder, part, "3").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RETURN_EXCEEDS_ISSUED"));
        UUID otherWorkOrder = plannedWorkOrderFor(manager, technician);
        giveBack(technician, otherWorkOrder, part, "1").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RETURN_EXCEEDS_ISSUED"));
    }

    @Test
    void noIssueOnAWorkOrderThatIsNotPlannedYet() throws Exception {
        receive(storekeeper, part, "5", "10").andExpect(status().isCreated());
        Map<String, Object> body = new HashMap<>();
        body.put("equipmentId", equipment(manager, "C"));
        body.put("type", "CORRECTIVE");
        body.put("title", "OT non planifié");
        UUID newWorkOrder = UUID.fromString(json(mvc.perform(post("/api/work-orders")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(body))).andExpect(status().isCreated()).andReturn())
                .get("summary").get("id").asText());
        issue(storekeeper, newWorkOrder, part, "1", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_NOT_OPEN"));
    }

    @Test
    void inventoryAdjustsToTheCountedQuantityWithAReasonAndOnlyForTheStorekeeper() throws Exception {
        receive(storekeeper, part, "10", "20").andExpect(status().isCreated());
        Map<String, Object> body = new HashMap<>();
        body.put("partId", part);
        body.put("countedQuantity", 7);
        body.put("reason", "Inventaire tournant : 3 roulements abîmés mis au rebut");
        mvc.perform(post("/api/stock/adjustments").header("Authorization", bearer(technician))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/stock/adjustments").header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.movement.quantity").value(-3.0))
                .andExpect(jsonPath("$.movement.unitCost").value(20.0))
                .andExpect(jsonPath("$.part.quantityOnHand").value(7.0))
                .andExpect(jsonPath("$.part.averageUnitCost").value(20.0));
        mvc.perform(post("/api/stock/adjustments").header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movement").value(nullValue()));
        body.put("reason", " ");
        mvc.perform(post("/api/stock/adjustments").header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isBadRequest());
        assertThat(ledgerSum(part)).isEqualByComparingTo("7");
    }
}
