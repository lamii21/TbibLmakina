package ma.emsi.tbiblmakina.stock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.stock.PartDtos.OpenPurchaseRequestRef;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Vues transverses du stock : alertes sous le seuil (EF-32), valorisation et classement ABC (EF-34). */
@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
@Tag(name = "Stock — pilotage")
public class StockController {

    private final NamedParameterJdbcTemplate jdbc;
    private final StockAnalyticsService analytics;

    @GetMapping("/valuation")
    @PreAuthorize("hasAnyAuthority('KPI_READ_STOCK', 'KPI_READ_ALL')")
    @Operation(summary = "Valorisation du stock au PMP, en MAD, par catégorie et par magasin (EF-34)")
    public StockAnalyticsService.ValuationResponse valuation() {
        return analytics.valuation();
    }

    @GetMapping("/abc")
    @PreAuthorize("hasAnyAuthority('KPI_READ_STOCK', 'KPI_READ_ALL')")
    @Operation(summary = "Classement ABC sur la valeur consommée des 12 derniers mois (80 % / 15 % / 5 %, EF-34)")
    public StockAnalyticsService.AbcResponse abc() {
        return analytics.abc();
    }

    /** Pièce sous son seuil minimum, avec sa demande d'achat ouverte s'il y en a une. */
    public record StockAlert(UUID partId, String reference, String name, String unit, PartCategory category,
            Criticality criticality, BigDecimal quantityOnHand, BigDecimal quantityReserved,
            BigDecimal quantityAvailable, BigDecimal minStock, BigDecimal shortage,
            OpenPurchaseRequestRef openPurchaseRequest) {
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAuthority('STOCK_READ')")
    @Operation(summary = "Pièces dont le disponible est sous le seuil minimum (les plus critiques et en manque d'abord)")
    @Transactional(readOnly = true)
    public List<StockAlert> alerts() {
        return jdbc.query("""
                SELECT p.id, p.reference, p.name, p.unit, p.category, p.criticality, p.quantity_on_hand,
                       p.quantity_reserved, p.min_stock, pr.id AS pr_id, pr.number AS pr_number, pr.status AS pr_status
                FROM parts p
                LEFT JOIN purchase_requests pr ON pr.part_id = p.id AND pr.status IN ('DRAFT', 'SENT')
                     AND pr.deleted_at IS NULL
                WHERE p.deleted_at IS NULL AND p.min_stock > 0
                  AND p.quantity_on_hand - p.quantity_reserved < p.min_stock
                ORDER BY p.criticality, (p.min_stock - (p.quantity_on_hand - p.quantity_reserved)) / p.min_stock DESC,
                         p.reference
                """, new MapSqlParameterSource(), (rs, i) -> {
                    BigDecimal available = rs.getBigDecimal("quantity_on_hand").subtract(rs.getBigDecimal("quantity_reserved"));
                    UUID prId = rs.getObject("pr_id", UUID.class);
                    return new StockAlert(rs.getObject("id", UUID.class), rs.getString("reference"), rs.getString("name"),
                            rs.getString("unit"), PartCategory.valueOf(rs.getString("category")),
                            Criticality.valueOf(rs.getString("criticality")), rs.getBigDecimal("quantity_on_hand"),
                            rs.getBigDecimal("quantity_reserved"), available, rs.getBigDecimal("min_stock"),
                            rs.getBigDecimal("min_stock").subtract(available),
                            prId == null ? null : new OpenPurchaseRequestRef(prId, rs.getString("pr_number"),
                                    rs.getString("pr_status")));
                });
    }
}
