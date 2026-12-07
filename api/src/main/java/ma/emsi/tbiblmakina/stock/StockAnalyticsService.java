package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.stock.AbcClassifier.Item;
import ma.emsi.tbiblmakina.stock.AbcClassifier.Ranked;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Valorisation du stock et classement ABC (EF-34). */
@Service
@RequiredArgsConstructor
public class StockAnalyticsService {

    /** Période du classement ABC : 12 mois glissants. */
    static final Duration ABC_PERIOD = Duration.ofDays(365);

    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    public record Bucket(String key, long parts, BigDecimal value) {
    }

    public record ValuationResponse(Instant at, long parts, BigDecimal totalValue, List<Bucket> byCategory,
            List<Bucket> byWarehouse) {
    }

    public record AbcLine(UUID partId, String reference, String name, PartCategory category, BigDecimal consumedValue,
            BigDecimal share, BigDecimal cumulativeShare, String abcClass) {
    }

    public record AbcClassSummary(String abcClass, long parts, BigDecimal consumedValue, BigDecimal share) {
    }

    public record AbcResponse(Instant from, Instant to, BigDecimal totalConsumedValue, List<AbcClassSummary> classes,
            List<AbcLine> parts) {
    }

    /** Valeur du stock physique au PMP, en MAD, par catégorie et par magasin. */
    @Transactional(readOnly = true)
    public ValuationResponse valuation() {
        List<Bucket> byCategory = buckets("category");
        List<Bucket> byWarehouse = buckets("COALESCE(warehouse, '')");
        long parts = byCategory.stream().mapToLong(Bucket::parts).sum();
        BigDecimal total = byCategory.stream().map(Bucket::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ValuationResponse(clock.instant(), parts, total, byCategory, byWarehouse);
    }

    private List<Bucket> buckets(String expression) {
        return jdbc.query("SELECT " + expression + " AS k, count(*) AS n, "
                + "ROUND(COALESCE(SUM(quantity_on_hand * average_unit_cost), 0), 2) AS v "
                + "FROM parts WHERE deleted_at IS NULL GROUP BY 1 ORDER BY 3 DESC, 1",
                new MapSqlParameterSource(), (rs, i) -> new Bucket(rs.getString("k"), rs.getLong("n"),
                        rs.getBigDecimal("v")));
    }

    /** Classement ABC sur la valeur consommée (sorties − retours) des 12 derniers mois. */
    @Transactional(readOnly = true)
    public AbcResponse abc() {
        Instant to = clock.instant();
        Instant from = to.minus(ABC_PERIOD);
        Map<UUID, Object[]> info = new HashMap<>();
        List<Item> items = new ArrayList<>();
        jdbc.query("""
                SELECT p.id, p.reference, p.name, p.category,
                       COALESCE(SUM(CASE sm.type WHEN 'ISSUE' THEN 1 ELSE -1 END * sm.quantity * sm.unit_cost), 0) AS value
                FROM parts p
                LEFT JOIN stock_movements sm ON sm.part_id = p.id AND sm.type IN ('ISSUE', 'RETURN')
                     AND sm.deleted_at IS NULL AND sm.occurred_at >= :from AND sm.occurred_at < :to
                WHERE p.deleted_at IS NULL
                GROUP BY p.id, p.reference, p.name, p.category
                """, new MapSqlParameterSource().addValue("from", Timestamp.from(from)).addValue("to", Timestamp.from(to)),
                rs -> {
                    UUID id = rs.getObject("id", UUID.class);
                    info.put(id, new Object[] {rs.getString("reference"), rs.getString("name"),
                            PartCategory.valueOf(rs.getString("category"))});
                    items.add(new Item(id, rs.getBigDecimal("value").max(BigDecimal.ZERO)));
                });
        List<Ranked> ranked = AbcClassifier.classify(items);
        BigDecimal total = ranked.stream().map(Ranked::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, long[]> counts = new LinkedHashMap<>();
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        for (String c : List.of("A", "B", "C")) {
            counts.put(c, new long[1]);
            values.put(c, BigDecimal.ZERO);
        }
        List<AbcLine> lines = new ArrayList<>();
        for (Ranked r : ranked) {
            Object[] p = info.get(r.partId());
            lines.add(new AbcLine(r.partId(), (String) p[0], (String) p[1], (PartCategory) p[2],
                    r.value().setScale(2, RoundingMode.HALF_UP), r.share(), r.cumulativeShare(), r.abcClass()));
            counts.get(r.abcClass())[0]++;
            values.merge(r.abcClass(), r.value(), BigDecimal::add);
        }
        List<AbcClassSummary> classes = new ArrayList<>();
        for (String c : List.of("A", "B", "C")) {
            BigDecimal v = values.get(c);
            classes.add(new AbcClassSummary(c, counts.get(c)[0], v.setScale(2, RoundingMode.HALF_UP),
                    total.signum() == 0 ? BigDecimal.ZERO : v.divide(total, 4, RoundingMode.HALF_UP)));
        }
        return new AbcResponse(from, to, total.setScale(2, RoundingMode.HALF_UP), classes, lines);
    }

    /** Recopie le classement dans {@code parts.abc_class} (filtre et tri du catalogue). */
    @Transactional
    public int refreshAbcClasses() {
        List<AbcLine> lines = abc().parts();
        MapSqlParameterSource[] batch = lines.stream().map(l -> new MapSqlParameterSource()
                .addValue("id", l.partId()).addValue("abc", l.abcClass())).toArray(MapSqlParameterSource[]::new);
        jdbc.batchUpdate("UPDATE parts SET abc_class = :abc WHERE id = :id AND abc_class IS DISTINCT FROM :abc", batch);
        return lines.size();
    }
}
