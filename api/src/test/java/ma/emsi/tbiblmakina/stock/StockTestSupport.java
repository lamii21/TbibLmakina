package ma.emsi.tbiblmakina.stock;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** Fixtures des tests d'intégration du module Stock (phase 5). */
public abstract class StockTestSupport extends InterventionTestSupport {

    @Autowired
    protected JdbcTemplate jdbc;

    protected User storekeeper() {
        return createUser(RoleCode.STOREKEEPER);
    }

    protected Map<String, Object> partBody(String reference, String minStock) {
        Map<String, Object> body = new HashMap<>();
        body.put("reference", reference);
        body.put("name", "Roulement " + reference);
        body.put("category", "BEARING");
        body.put("unit", "u");
        body.put("warehouse", "MAG-IT");
        body.put("aisle", "A1");
        body.put("bin", "C01");
        body.put("minStock", new BigDecimal(minStock));
        body.put("safetyStock", BigDecimal.ONE);
        body.put("criticality", "B");
        return body;
    }

    /** Crée une pièce (magasinier) et renvoie son id. */
    protected UUID part(User storekeeper, String minStock) throws Exception {
        return UUID.fromString(json(mvc.perform(post("/api/parts").header("Authorization", bearer(storekeeper))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(partBody(uniqueCode("P"), minStock))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText());
    }

    protected JsonNode partState(User user, UUID partId) throws Exception {
        return json(mvc.perform(get("/api/parts/" + partId).header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn());
    }

    protected ResultActions receive(User storekeeper, UUID partId, String quantity, String unitCost) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("partId", partId);
        body.put("quantity", new BigDecimal(quantity));
        body.put("unitCost", new BigDecimal(unitCost));
        return mvc.perform(post("/api/stock/receipts").header("Authorization", bearer(storekeeper))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    protected ResultActions issue(User user, UUID workOrderId, UUID partId, String quantity, UUID id) throws Exception {
        return workOrderMovement(user, workOrderId, "issues", partId, quantity, id);
    }

    protected ResultActions giveBack(User user, UUID workOrderId, UUID partId, String quantity) throws Exception {
        return workOrderMovement(user, workOrderId, "returns", partId, quantity, null);
    }

    private ResultActions workOrderMovement(User user, UUID workOrderId, String kind, UUID partId, String quantity,
            UUID id) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("id", id);
        body.put("partId", partId);
        body.put("quantity", new BigDecimal(quantity));
        return mvc.perform(post("/api/work-orders/" + workOrderId + "/parts/" + kind)
                .header("Authorization", bearer(user)).contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    protected ResultActions reserve(User user, UUID workOrderId, UUID partId, String quantity) throws Exception {
        return mvc.perform(put("/api/work-orders/" + workOrderId + "/parts/" + partId + "/reservation")
                .header("Authorization", bearer(user)).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("quantity", new BigDecimal(quantity)))));
    }

    /** Mène un OT planifié (équipement de criticité B, sans arrêt) jusqu'à la clôture. */
    protected void runToClosed(User manager, User technician, UUID workOrderId) throws Exception {
        transition(technician, workOrderId, "IN_PROGRESS").andExpect(status().isOk());
        report(technician, workOrderId, failureCode(ma.emsi.tbiblmakina.failurecode.FailureCodeType.CAUSE),
                failureCode(ma.emsi.tbiblmakina.failurecode.FailureCodeType.REMEDY));
        labor(technician, workOrderId, java.time.Instant.now().minusSeconds(3600), java.time.Instant.now().minusSeconds(600))
                .andExpect(status().is2xxSuccessful());
        transition(technician, workOrderId, "DONE").andExpect(status().isOk());
        transition(manager, workOrderId, "CLOSED").andExpect(status().isOk());
    }

    /** OT planifié affecté au technicien, sur un équipement neuf. */
    protected UUID plannedWorkOrderFor(User manager, User technician) throws Exception {
        return plannedWorkOrder(manager, equipment(manager, "B"), null, technician);
    }

    /** Somme signée des mouvements, recalculée en SQL (vérité de référence du stock). */
    protected BigDecimal ledgerSum(UUID partId) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE type WHEN 'ISSUE' THEN -quantity ELSE quantity END), 0)
                FROM stock_movements WHERE part_id = ? AND deleted_at IS NULL""", BigDecimal.class, partId);
    }
}
