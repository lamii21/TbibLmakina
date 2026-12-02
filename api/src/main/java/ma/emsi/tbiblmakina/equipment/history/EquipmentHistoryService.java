package ma.emsi.tbiblmakina.equipment.history;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.Permission;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Historique d'un équipement (EF-05) : DI, OT, pièces consommées et coûts sur une timeline.
 *
 * <p>Les tables DI/OT/stock existent depuis la phase 1 : les requêtes sont donc réelles et la
 * timeline se remplira avec les modules Interventions et Stock, sans changer le contrat.
 *
 * <p>RBAC (§3.1), filtré ici et pas seulement par l'annotation du contrôleur :
 * DI toutes (WORK_REQUEST_READ_ALL) ou les siennes (WORK_REQUEST_READ_OWN) ; OT tous
 * (WORK_ORDER_READ_ALL) ou ceux qui lui sont affectés (WORK_ORDER_READ_ASSIGNED) ; coûts
 * uniquement avec KPI_READ_ALL.
 */
@Service
@RequiredArgsConstructor
public class EquipmentHistoryService {

    private static final String WORK_ORDER_COSTS = """
            SELECT wo.id, wo.number, wo.title, wo.status,
                   COALESCE(wo.actual_start, wo.planned_start, wo.created_at) AS occurred_at,
                   wo.external_cost,
                   COALESCE((SELECT SUM(EXTRACT(EPOCH FROM (l.finished_at - l.started_at)) / 3600
                                        * COALESCE(l.hourly_rate, u.hourly_rate, 0))
                             FROM work_order_labor l JOIN users u ON u.id = l.technician_id
                             WHERE l.work_order_id = wo.id AND l.deleted_at IS NULL AND l.finished_at IS NOT NULL), 0)
                       AS labor_cost,
                   COALESCE((SELECT SUM(CASE sm.type WHEN 'RETURN' THEN -1 ELSE 1 END * sm.quantity
                                        * COALESCE(sm.unit_cost, p.unit_price))
                             FROM stock_movements sm JOIN parts p ON p.id = sm.part_id
                             WHERE sm.work_order_id = wo.id AND sm.type IN ('OUT', 'RETURN')
                               AND sm.deleted_at IS NULL), 0) AS parts_cost
            FROM work_orders wo
            WHERE wo.equipment_id = :equipmentId AND wo.deleted_at IS NULL
              AND (CAST(:from AS timestamptz) IS NULL OR COALESCE(wo.actual_start, wo.planned_start, wo.created_at) >= :from)
              AND (CAST(:to AS timestamptz) IS NULL OR COALESCE(wo.actual_start, wo.planned_start, wo.created_at) < :to)
              AND (:allWorkOrders OR EXISTS (SELECT 1 FROM work_order_assignments a
                                             WHERE a.work_order_id = wo.id AND a.technician_id = CAST(:userId AS uuid)
                                               AND a.deleted_at IS NULL))
            """;

    private static final String WORK_REQUESTS = """
            SELECT wr.id, wr.number, wr.description, wr.status, wr.observed_at
            FROM work_requests wr
            WHERE wr.equipment_id = :equipmentId AND wr.deleted_at IS NULL
              AND (CAST(:from AS timestamptz) IS NULL OR wr.observed_at >= :from)
              AND (CAST(:to AS timestamptz) IS NULL OR wr.observed_at < :to)
              AND (:allWorkRequests OR wr.requested_by = CAST(:userId AS uuid))
            """;

    private static final String PART_CONSUMPTIONS = """
            SELECT sm.id, sm.occurred_at, sm.type, p.reference, p.name,
                   CASE sm.type WHEN 'RETURN' THEN -sm.quantity ELSE sm.quantity END AS quantity,
                   CASE sm.type WHEN 'RETURN' THEN -1 ELSE 1 END * sm.quantity * COALESCE(sm.unit_cost, p.unit_price)
                       AS cost
            FROM stock_movements sm
            JOIN work_orders wo ON wo.id = sm.work_order_id
            JOIN parts p ON p.id = sm.part_id
            WHERE wo.equipment_id = :equipmentId AND sm.type IN ('OUT', 'RETURN')
              AND sm.deleted_at IS NULL AND wo.deleted_at IS NULL
              AND (CAST(:from AS timestamptz) IS NULL OR sm.occurred_at >= :from)
              AND (CAST(:to AS timestamptz) IS NULL OR sm.occurred_at < :to)
              AND (:allWorkOrders OR EXISTS (SELECT 1 FROM work_order_assignments a
                                             WHERE a.work_order_id = wo.id AND a.technician_id = CAST(:userId AS uuid)
                                               AND a.deleted_at IS NULL))
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final EquipmentRepository equipmentRepository;

    @Transactional(readOnly = true)
    public EquipmentHistoryResponse history(UUID equipmentId, Instant from, Instant to) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw ApiException.notFound("Equipment", equipmentId);
        }
        boolean allRequests = CurrentUser.has(Permission.WORK_REQUEST_READ_ALL);
        boolean ownRequests = CurrentUser.has(Permission.WORK_REQUEST_READ_OWN);
        boolean allOrders = CurrentUser.has(Permission.WORK_ORDER_READ_ALL);
        boolean assignedOrders = CurrentUser.has(Permission.WORK_ORDER_READ_ASSIGNED);
        boolean costs = CurrentUser.has(Permission.KPI_READ_ALL);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("equipmentId", equipmentId)
                .addValue("from", from == null ? null : from.atOffset(ZoneOffset.UTC), java.sql.Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("to", to == null ? null : to.atOffset(ZoneOffset.UTC), java.sql.Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("userId", CurrentUser.id().orElse(null))
                .addValue("allWorkRequests", allRequests)
                .addValue("allWorkOrders", allOrders);

        List<HistoryEvent> events = new ArrayList<>();
        int workRequests = 0;
        int workOrders = 0;
        BigDecimal labor = BigDecimal.ZERO;
        BigDecimal parts = BigDecimal.ZERO;
        BigDecimal external = BigDecimal.ZERO;

        if (allRequests || ownRequests) {
            List<HistoryEvent> wr = jdbc.query(WORK_REQUESTS, params, (rs, i) -> new HistoryEvent(
                    HistoryEvent.Type.WORK_REQUEST, rs.getObject("id", UUID.class), instant(rs, "observed_at"),
                    rs.getString("number"), abbreviate(rs.getString("description")), rs.getString("status"), null, null));
            workRequests = wr.size();
            events.addAll(wr);
        }
        if (allOrders || assignedOrders) {
            List<Object[]> rows = jdbc.query(WORK_ORDER_COSTS, params, (rs, i) -> new Object[] {
                    rs.getObject("id", UUID.class), instant(rs, "occurred_at"), rs.getString("number"),
                    rs.getString("title"), rs.getString("status"), rs.getBigDecimal("labor_cost"),
                    rs.getBigDecimal("parts_cost"), rs.getBigDecimal("external_cost")});
            for (Object[] r : rows) {
                BigDecimal l = (BigDecimal) r[5];
                BigDecimal p = (BigDecimal) r[6];
                BigDecimal e = (BigDecimal) r[7];
                labor = labor.add(l);
                parts = parts.add(p);
                external = external.add(e);
                events.add(new HistoryEvent(HistoryEvent.Type.WORK_ORDER, (UUID) r[0], (Instant) r[1], (String) r[2],
                        (String) r[3], (String) r[4], null, costs ? money(l.add(p).add(e)) : null));
            }
            workOrders = rows.size();
            events.addAll(jdbc.query(PART_CONSUMPTIONS, params, (rs, i) -> new HistoryEvent(
                    HistoryEvent.Type.PART_CONSUMPTION, rs.getObject("id", UUID.class), instant(rs, "occurred_at"),
                    rs.getString("reference"), rs.getString("name"), rs.getString("type"),
                    rs.getBigDecimal("quantity"), costs ? money(rs.getBigDecimal("cost")) : null)));
        }
        events.sort(Comparator.comparing(HistoryEvent::occurredAt).reversed());

        EquipmentHistoryResponse.Totals totals = costs
                ? new EquipmentHistoryResponse.Totals(workRequests, workOrders, money(labor), money(parts),
                        money(external), money(labor.add(parts).add(external)))
                : new EquipmentHistoryResponse.Totals(workRequests, workOrders, null, null, null, null);
        return new EquipmentHistoryResponse(equipmentId, events, totals);
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts == null ? null : ts.toInstant();
    }

    private static BigDecimal money(BigDecimal value) {
        return value == null ? null : value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private static String abbreviate(String text) {
        if (text == null) {
            return null;
        }
        String oneLine = text.replaceAll("\\s+", " ").trim();
        return oneLine.length() <= 200 ? oneLine : oneLine.substring(0, 199) + "…";
    }
}
