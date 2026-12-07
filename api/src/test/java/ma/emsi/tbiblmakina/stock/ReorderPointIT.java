package ma.emsi.tbiblmakina.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * EI-14 : point de commande dynamique calculé sur les sorties nettes des 90 derniers jours, délai du
 * fournisseur préféré (fiche pièce-fournisseur, puis fournisseur, puis valeur par défaut), et
 * quantité suggérée reprise par la demande d'achat automatique.
 */
class ReorderPointIT extends StockTestSupport {

    private User storekeeper;
    private User technician;
    private UUID workOrder;

    @BeforeEach
    void setUp() throws Exception {
        storekeeper = storekeeper();
        User manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
        workOrder = plannedWorkOrderFor(manager, technician);
    }

    private UUID supplier(Integer leadTimeDays) {
        UUID id = UuidV7.generate();
        jdbc.update("INSERT INTO suppliers (id, name, lead_time_days) VALUES (?, ?, ?)", id, uniqueCode("Fournisseur"),
                leadTimeDays);
        return id;
    }

    private void prefer(UUID part, UUID supplier, Integer partLeadTimeDays) {
        jdbc.update("INSERT INTO part_suppliers (part_id, supplier_id, unit_price, lead_time_days) VALUES (?, ?, 50, ?)",
                part, supplier, partLeadTimeDays);
        jdbc.update("UPDATE parts SET preferred_supplier_id = ? WHERE id = ?", supplier, part);
    }

    private JsonNode reorderPoint(User user, UUID part) throws Exception {
        return json(mvc.perform(get("/api/parts/" + part + "/reorder-point").header("Authorization", bearer(user)))
                .andExpect(status().isOk()).andReturn());
    }

    @Test
    void computesTheReorderPointFromNetIssuesOfTheWindowAndTheSupplierLeadTime() throws Exception {
        UUID part = part(storekeeper, "1"); // stock de sécurité 1 (partBody)
        prefer(part, supplier(7), 10);
        receive(storekeeper, part, "12", "50").andExpect(status().isCreated());
        issue(technician, workOrder, part, "9", null).andExpect(status().isCreated());
        giveBack(technician, workOrder, part, "1").andExpect(status().isCreated());
        // Sortie ancienne, hors de la fenêtre de 90 jours : ignorée.
        UUID old = UuidV7.generate();
        issue(technician, workOrder, part, "2", old).andExpect(status().isCreated());
        jdbc.update("UPDATE stock_movements SET occurred_at = now() - interval '120 days' WHERE id = ?", old);

        JsonNode r = reorderPoint(technician, part);
        assertThat(r.get("windowDays").asInt()).isEqualTo(90);
        assertThat(r.get("consumedQuantity").decimalValue()).isEqualByComparingTo("8");
        assertThat(r.get("averageDailyConsumption").decimalValue()).isEqualByComparingTo("0.0889");
        assertThat(r.get("leadTimeDays").asInt()).isEqualTo(10);
        assertThat(r.get("leadTimeSource").asText()).isEqualTo("PART_SUPPLIER");
        assertThat(r.get("supplier").get("name").asText()).startsWith("Fournisseur");
        assertThat(r.get("safetyStock").decimalValue()).isEqualByComparingTo("1");
        assertThat(r.get("reorderPoint").decimalValue()).isEqualByComparingTo("1.89");
        assertThat(r.get("orderCycleDays").asInt()).isEqualTo(30);
        assertThat(r.get("quantityAvailable").decimalValue()).isEqualByComparingTo("2");
        assertThat(r.get("suggestedQuantity").decimalValue()).isEqualByComparingTo("3");
        assertThat(r.get("belowReorderPoint").asBoolean()).isFalse();
        assertThat(r.get("reorderPointFormula").asText()).contains("leadTimeDays");
        assertThat(r.get("suggestedQuantityFormula").asText()).contains("orderCycleDays");

        // Sans délai sur la fiche pièce-fournisseur : délai du fournisseur.
        jdbc.update("UPDATE part_suppliers SET lead_time_days = NULL WHERE part_id = ?", part);
        r = reorderPoint(storekeeper, part);
        assertThat(r.get("leadTimeSource").asText()).isEqualTo("SUPPLIER");
        assertThat(r.get("leadTimeDays").asInt()).isEqualTo(7);
        assertThat(r.get("reorderPoint").decimalValue()).isEqualByComparingTo("1.62"); // 0,0889 × 7 + 1
    }

    @Test
    void withoutPreferredSupplierTheDefaultLeadTimeIsUsedAndFlagged() throws Exception {
        UUID part = part(storekeeper, "1");
        JsonNode r = reorderPoint(storekeeper, part);
        assertThat(r.get("leadTimeSource").asText()).isEqualTo("DEFAULT");
        assertThat(r.get("leadTimeDays").asInt()).isEqualTo(14);
        assertThat(r.get("supplier").isNull()).isTrue();
        assertThat(r.get("averageDailyConsumption").decimalValue()).isEqualByComparingTo("0");
        assertThat(r.get("reorderPoint").decimalValue()).isEqualByComparingTo("1");
        assertThat(r.get("belowReorderPoint").asBoolean()).isTrue();
    }

    @Test
    void theAutomaticPurchaseRequestOrdersTheSuggestedQuantity() throws Exception {
        UUID part = part(storekeeper, "3");
        prefer(part, supplier(null), 10);
        receive(storekeeper, part, "10", "50").andExpect(status().isCreated());
        // Disponible 2 < seuil 3 : demande automatique. Règle sans EI-14 : 3 + 1 − 2 = 2.
        // EI-14 : ⌈(0,0889 × 10 + 1) + 0,0889 × 30 − 2⌉ = ⌈1,89 + 2,667 − 2⌉ = 3.
        issue(technician, workOrder, part, "8", null).andExpect(status().isCreated());
        BigDecimal quantity = jdbc.queryForObject(
                "SELECT quantity FROM purchase_requests WHERE part_id = ? AND status = 'DRAFT'", BigDecimal.class, part);
        assertThat(quantity).isEqualByComparingTo("3");
    }

    @Test
    void operatorsCannotReadTheStock() throws Exception {
        UUID part = part(storekeeper, "1");
        mvc.perform(get("/api/parts/" + part + "/reorder-point")
                        .header("Authorization", bearer(createUser(RoleCode.OPERATOR))))
                .andExpect(status().isForbidden());
    }
}
