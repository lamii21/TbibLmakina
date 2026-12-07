package ma.emsi.tbiblmakina.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/**
 * EF-34 : valorisation au PMP et classement ABC sur la consommation de 12 mois. La base est
 * partagée entre les tests : on vérifie nos pièces et la cohérence du classement, le découpage
 * 80/15/5 lui-même est couvert par {@link AbcClassifierTest}.
 */
class StockAnalyticsIT extends StockTestSupport {

    @Autowired
    StockAnalyticsService analytics;

    @Test
    void valuationSumsOnHandTimesAverageCostPerWarehouse() throws Exception {
        User storekeeper = storekeeper();
        String warehouse = uniqueCode("VAL");
        for (String[] p : new String[][] {{"4", "125.5"}, {"10", "3"}}) {
            Map<String, Object> body = partBody(uniqueCode("V"), "0");
            body.put("warehouse", warehouse);
            UUID id = UUID.fromString(json(mvc.perform(post("/api/parts").header("Authorization", bearer(storekeeper))
                    .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                    .andExpect(status().isCreated()).andReturn()).get("id").asText());
            receive(storekeeper, id, p[0], p[1]).andExpect(status().isCreated());
        }
        JsonNode valuation = json(mvc.perform(get("/api/stock/valuation").header("Authorization", bearer(storekeeper)))
                .andExpect(status().isOk()).andReturn());
        JsonNode bucket = null;
        for (JsonNode b : valuation.get("byWarehouse")) {
            if (warehouse.equals(b.get("key").asText())) {
                bucket = b;
            }
        }
        assertThat(bucket).isNotNull();
        assertThat(bucket.get("value").decimalValue()).isEqualByComparingTo("532"); // 4 × 125,5 + 10 × 3
        assertThat(bucket.get("parts").asLong()).isEqualTo(2);
        mvc.perform(get("/api/stock/valuation").header("Authorization", bearer(createUser(RoleCode.MANAGEMENT))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/stock/valuation").header("Authorization", bearer(createUser(RoleCode.TECHNICIAN))))
                .andExpect(status().isForbidden());
    }

    @Test
    void abcRanksPartsByConsumedValueAndRefreshesTheCatalogueCache() throws Exception {
        User storekeeper = storekeeper();
        User manager = manager();
        User technician = createUser(RoleCode.TECHNICIAN);
        UUID workOrder = plannedWorkOrderFor(manager, technician);
        UUID heavy = part(storekeeper, "0");
        UUID idle = part(storekeeper, "0");
        receive(storekeeper, heavy, "1000", "900").andExpect(status().isCreated());
        receive(storekeeper, idle, "5", "10").andExpect(status().isCreated());
        issue(storekeeper, workOrder, heavy, "900", null).andExpect(status().isCreated()); // 810 000 MAD
        giveBack(storekeeper, workOrder, heavy, "100").andExpect(status().isCreated());   // net 720 000 MAD

        JsonNode abc = json(mvc.perform(get("/api/stock/abc").header("Authorization", bearer(storekeeper)))
                .andExpect(status().isOk()).andReturn());
        BigDecimal previous = null;
        BigDecimal cumulative = BigDecimal.ZERO;
        JsonNode heavyLine = null;
        JsonNode idleLine = null;
        for (JsonNode line : abc.get("parts")) {
            BigDecimal value = line.get("consumedValue").decimalValue();
            if (previous != null) {
                assertThat(value).isLessThanOrEqualTo(previous);
            }
            String expected = cumulative.compareTo(new BigDecimal("0.80")) < 0 ? "A"
                    : cumulative.compareTo(new BigDecimal("0.95")) < 0 ? "B" : "C";
            if (value.signum() > 0) {
                assertThat(line.get("abcClass").asText()).isEqualTo(expected);
            }
            cumulative = line.get("cumulativeShare").decimalValue();
            previous = value;
            if (heavy.toString().equals(line.get("partId").asText())) {
                heavyLine = line;
            }
            if (idle.toString().equals(line.get("partId").asText())) {
                idleLine = line;
            }
        }
        assertThat(heavyLine.get("consumedValue").decimalValue()).isEqualByComparingTo("720000");
        assertThat(idleLine.get("abcClass").asText()).isEqualTo("C");

        analytics.refreshAbcClasses();
        assertThat(partState(storekeeper, idle).get("abcClass").asText()).isEqualTo("C");
        assertThat(partState(storekeeper, heavy).get("abcClass").asText()).isEqualTo(heavyLine.get("abcClass").asText());
    }
}
