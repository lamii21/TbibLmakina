package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import ma.emsi.tbiblmakina.stock.ReorderCalculator.Input;
import ma.emsi.tbiblmakina.stock.ReorderCalculator.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Point de commande dynamique d'une pièce (EI-14) : consommation nette des derniers jours, délai du
 * fournisseur préféré, stock de sécurité. Le délai vient de la fiche pièce-fournisseur, sinon du
 * fournisseur, sinon de la valeur par défaut ({@code app.stock.default-lead-time-days}) ; la réponse
 * indique la source retenue.
 */
@Service
public class ReorderPointService {

    public enum LeadTimeSource { PART_SUPPLIER, SUPPLIER, DEFAULT }

    public record SupplierRef(UUID id, String name) {
    }

    public record ReorderPointResponse(UUID partId, Instant from, Instant to, int windowDays,
            BigDecimal consumedQuantity, BigDecimal averageDailyConsumption, int leadTimeDays,
            LeadTimeSource leadTimeSource, SupplierRef supplier, BigDecimal safetyStock, BigDecimal reorderPoint,
            int orderCycleDays, BigDecimal quantityAvailable, BigDecimal suggestedQuantity, boolean belowReorderPoint,
            String reorderPointFormula, String suggestedQuantityFormula) {
    }

    private final PartService partService;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;
    private final int windowDays;
    private final int defaultLeadTimeDays;
    private final int orderCycleDays;

    public ReorderPointService(PartService partService, NamedParameterJdbcTemplate jdbc, Clock clock,
            @Value("${app.stock.consumption-window-days:90}") int windowDays,
            @Value("${app.stock.default-lead-time-days:14}") int defaultLeadTimeDays,
            @Value("${app.stock.order-cycle-days:30}") int orderCycleDays) {
        this.partService = partService;
        this.jdbc = jdbc;
        this.clock = clock;
        this.windowDays = windowDays;
        this.defaultLeadTimeDays = defaultLeadTimeDays;
        this.orderCycleDays = orderCycleDays;
    }

    @Transactional(readOnly = true)
    public ReorderPointResponse of(UUID partId) {
        return compute(partService.find(partId));
    }

    /** Calcul pour une pièce déjà chargée (et verrouillée, lors d'une demande automatique). */
    ReorderPointResponse compute(Part part) {
        Instant to = clock.instant();
        Instant from = to.minus(windowDays, ChronoUnit.DAYS);
        MapSqlParameterSource params = new MapSqlParameterSource("part", part.getId()).addValue("from",
                java.sql.Timestamp.from(from));
        BigDecimal consumed = jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE type WHEN 'ISSUE' THEN quantity ELSE -quantity END), 0)
                FROM stock_movements
                WHERE part_id = :part AND type IN ('ISSUE', 'RETURN') AND occurred_at >= :from AND deleted_at IS NULL
                """, params, BigDecimal.class);

        LeadTimeSource source = LeadTimeSource.DEFAULT;
        int leadTime = defaultLeadTimeDays;
        SupplierRef supplier = null;
        if (part.getPreferredSupplierId() != null) {
            var row = jdbc.queryForMap("""
                    SELECT s.id, s.name, s.lead_time_days AS supplier_lead, ps.lead_time_days AS part_lead
                    FROM suppliers s
                    LEFT JOIN part_suppliers ps ON ps.supplier_id = s.id AND ps.part_id = :part
                    WHERE s.id = :supplier
                    """, params.addValue("supplier", part.getPreferredSupplierId()));
            supplier = new SupplierRef((UUID) row.get("id"), (String) row.get("name"));
            if (row.get("part_lead") != null) {
                leadTime = ((Number) row.get("part_lead")).intValue();
                source = LeadTimeSource.PART_SUPPLIER;
            } else if (row.get("supplier_lead") != null) {
                leadTime = ((Number) row.get("supplier_lead")).intValue();
                source = LeadTimeSource.SUPPLIER;
            }
        }

        BigDecimal available = part.getQuantityAvailable();
        Result r = ReorderCalculator.compute(new Input(consumed, windowDays, leadTime, part.getSafetyStock(),
                available, orderCycleDays));
        return new ReorderPointResponse(part.getId(), from, to, windowDays, consumed.max(BigDecimal.ZERO),
                r.averageDailyConsumption(), leadTime, source, supplier, part.getSafetyStock(), r.reorderPoint(),
                orderCycleDays, available, r.suggestedQuantity(), r.belowReorderPoint(),
                ReorderCalculator.REORDER_POINT_FORMULA, ReorderCalculator.SUGGESTED_QUANTITY_FORMULA);
    }
}
