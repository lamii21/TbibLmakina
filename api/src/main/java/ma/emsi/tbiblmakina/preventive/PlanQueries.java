package ma.emsi.tbiblmakina.preventive;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.LastCompletion;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.MeterState;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Lectures SQL du module préventif : réalisations et OT ouvert d'un plan, rythme d'un compteur,
 * références d'équipement. Requêtes groupées par lot de plans pour les listes.
 */
@Component
@RequiredArgsConstructor
public class PlanQueries {

    static final String OPEN_STATUSES = "('NEW', 'PLANNED', 'IN_PROGRESS', 'WAITING_PARTS')";
    /** Fenêtre du rythme moyen d'un compteur (ADR 0010). */
    static final Duration RATE_WINDOW = Duration.ofDays(30);

    private final NamedParameterJdbcTemplate jdbc;

    /** OT d'un plan, cité dans une réponse. */
    public record WorkOrderRef(UUID id, String number, WorkOrderStatus status, Instant plannedStart, Instant dueAt,
            Instant actualEnd, BigDecimal meterValueAtCompletion, Instant closedAt) {
    }

    public record EquipmentRef(UUID id, String code, String name, UUID siteId, String siteCode) {
    }

    public record MeterRef(UUID id, String name, String unit, BigDecimal currentValue, Instant lastReadingAt) {
    }

    /** Dernière réalisation (OT DONE ou CLÔTURÉ) de chaque plan, date dans le fuseau donné. */
    public Map<UUID, LastCompletion> lastCompletions(Collection<UUID> planIds, ZoneId zone) {
        Map<UUID, LastCompletion> result = new HashMap<>();
        if (planIds.isEmpty()) {
            return result;
        }
        jdbc.query("""
                SELECT DISTINCT ON (preventive_plan_id) preventive_plan_id, actual_end, meter_value_at_completion
                FROM work_orders
                WHERE preventive_plan_id IN (:ids) AND status IN ('DONE', 'CLOSED') AND deleted_at IS NULL
                  AND actual_end IS NOT NULL
                ORDER BY preventive_plan_id, actual_end DESC
                """, new MapSqlParameterSource("ids", planIds), rs -> {
                    Instant end = rs.getTimestamp("actual_end").toInstant();
                    result.put(rs.getObject("preventive_plan_id", UUID.class),
                            new LastCompletion(LocalDate.ofInstant(end, zone), rs.getBigDecimal("meter_value_at_completion")));
                });
        return result;
    }

    public LastCompletion lastCompletion(UUID planId, ZoneId zone) {
        return lastCompletions(List.of(planId), zone).getOrDefault(planId, LastCompletion.NONE);
    }

    /** OT préventif ouvert de chaque plan (au plus un, index uq_work_orders_open_preventive). */
    public Map<UUID, WorkOrderRef> openWorkOrders(Collection<UUID> planIds) {
        Map<UUID, WorkOrderRef> result = new HashMap<>();
        if (planIds.isEmpty()) {
            return result;
        }
        jdbc.query("SELECT preventive_plan_id, " + WO_COLUMNS + " FROM work_orders WHERE preventive_plan_id IN (:ids)"
                        + " AND type = 'PREVENTIVE' AND status IN " + OPEN_STATUSES + " AND deleted_at IS NULL",
                new MapSqlParameterSource("ids", planIds),
                rs -> {
                    result.put(rs.getObject("preventive_plan_id", UUID.class), workOrder(rs));
                });
        return result;
    }

    public Optional<WorkOrderRef> openWorkOrder(UUID planId) {
        return Optional.ofNullable(openWorkOrders(List.of(planId)).get(planId));
    }

    /** Historique des OT générés par un plan, du plus récent au plus ancien. */
    public List<WorkOrderRef> workOrdersOf(UUID planId, int limit) {
        return jdbc.query("SELECT " + WO_COLUMNS + " FROM work_orders WHERE preventive_plan_id = :id"
                        + " AND deleted_at IS NULL ORDER BY created_at DESC LIMIT :limit",
                new MapSqlParameterSource("id", planId).addValue("limit", limit), (rs, i) -> workOrder(rs));
    }

    public Map<UUID, EquipmentRef> equipment(Collection<UUID> ids) {
        Map<UUID, EquipmentRef> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        jdbc.query("""
                SELECT e.id, e.code, e.name, s.id AS site_id, s.code AS site_code
                FROM equipment e JOIN areas a ON a.id = e.area_id JOIN sites s ON s.id = a.site_id
                WHERE e.id IN (:ids)
                """, new MapSqlParameterSource("ids", ids), rs -> {
                    UUID id = rs.getObject("id", UUID.class);
                    result.put(id, new EquipmentRef(id, rs.getString("code"), rs.getString("name"),
                            rs.getObject("site_id", UUID.class), rs.getString("site_code")));
                });
        return result;
    }

    public Map<UUID, MeterRef> meters(Collection<UUID> ids) {
        Map<UUID, MeterRef> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        jdbc.query("SELECT id, name, unit, current_value, last_reading_at FROM meters WHERE id IN (:ids)",
                new MapSqlParameterSource("ids", ids), rs -> {
                    UUID id = rs.getObject("id", UUID.class);
                    Timestamp last = rs.getTimestamp("last_reading_at");
                    result.put(id, new MeterRef(id, rs.getString("name"), rs.getString("unit"),
                            rs.getBigDecimal("current_value"), last == null ? null : last.toInstant()));
                });
        return result;
    }

    /**
     * État d'un compteur pour l'échéance : valeur courante et rythme moyen par jour sur les 30
     * derniers jours (dernier relevé d'avant la fenêtre, sinon le premier de la fenêtre).
     * Rythme nul si l'historique couvre moins d'un jour.
     */
    public MeterState meterState(MeterRef meter, Instant now) {
        if (meter == null || meter.currentValue() == null || meter.lastReadingAt() == null) {
            return new MeterState(meter == null ? null : meter.currentValue(), null);
        }
        Instant windowStart = now.minus(RATE_WINDOW);
        MapSqlParameterSource params = new MapSqlParameterSource("meter", meter.id())
                .addValue("start", Timestamp.from(windowStart));
        List<Object[]> base = jdbc.query("""
                (SELECT value, read_at FROM meter_readings
                 WHERE meter_id = :meter AND deleted_at IS NULL AND read_at <= :start
                 ORDER BY read_at DESC LIMIT 1)
                UNION ALL
                (SELECT value, read_at FROM meter_readings
                 WHERE meter_id = :meter AND deleted_at IS NULL AND read_at > :start
                 ORDER BY read_at ASC LIMIT 1)
                """, params, (rs, i) -> new Object[] {rs.getBigDecimal("value"), rs.getTimestamp("read_at").toInstant()});
        if (base.isEmpty()) {
            return new MeterState(meter.currentValue(), null);
        }
        BigDecimal startValue = (BigDecimal) base.get(0)[0];
        Instant startAt = (Instant) base.get(0)[1];
        double days = Duration.between(startAt, meter.lastReadingAt()).toSeconds() / 86_400.0;
        if (days < 1.0) {
            return new MeterState(meter.currentValue(), null);
        }
        BigDecimal rate = meter.currentValue().subtract(startValue)
                .divide(BigDecimal.valueOf(days), 3, RoundingMode.HALF_UP);
        return new MeterState(meter.currentValue(), rate.signum() > 0 ? rate : null);
    }

    private static final String WO_COLUMNS =
            "id, number, status, planned_start, due_at, actual_end, meter_value_at_completion, closed_at";

    private static WorkOrderRef workOrder(ResultSet rs) throws SQLException {
        return new WorkOrderRef(rs.getObject("id", UUID.class), rs.getString("number"),
                WorkOrderStatus.valueOf(rs.getString("status")), instant(rs, "planned_start"), instant(rs, "due_at"),
                instant(rs, "actual_end"), rs.getBigDecimal("meter_value_at_completion"), instant(rs, "closed_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts == null ? null : ts.toInstant();
    }
}
