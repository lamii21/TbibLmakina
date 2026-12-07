package ma.emsi.tbiblmakina.stock;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    /** Somme signée des mouvements, recalculée en SQL (vérité de référence du stock). */
    protected BigDecimal ledgerSum(UUID partId) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE type WHEN 'ISSUE' THEN -quantity ELSE quantity END), 0)
                FROM stock_movements WHERE part_id = ? AND deleted_at IS NULL""", BigDecimal.class, partId);
    }
}
