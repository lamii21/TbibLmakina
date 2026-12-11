package ma.emsi.tbiblmakina.sync;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.equipment.EquipmentService;
import ma.emsi.tbiblmakina.failurecode.FailureCodeDtos.FailureCodeResponse;
import ma.emsi.tbiblmakina.failurecode.FailureCodeRepository;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.sync.SyncDtos.ConflictSummary;
import ma.emsi.tbiblmakina.sync.SyncDtos.SyncChanges;
import ma.emsi.tbiblmakina.sync.SyncDtos.WorkOrderChange;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Flux incrémental du mobile (ENF-04, ENF-06, ADR 0015) : ce qui a changé dans le périmètre du technicien
 * connecté depuis son curseur. Le périmètre : ses OT (affectation active), les équipements de son site, les
 * codes de panne. Les retraits viennent de {@code deleted_at} ou des traces {@code sync_tombstones}.
 */
@Service
@RequiredArgsConstructor
public class SyncChangesService {

    private static final Instant EPOCH = Instant.EPOCH;

    private final NamedParameterJdbcTemplate jdbc;
    private final UserRepository userRepository;
    private final EquipmentService equipmentService;
    private final FailureCodeRepository failureCodeRepository;
    private final SyncConflictRepository conflictRepository;
    private final Clock clock;

    @Value("${app.sync.retention:30d}")
    private Duration retention;

    @Transactional(readOnly = true)
    public SyncChanges changes(String cursorParam) {
        ChangeCursor since = cursorParam == null || cursorParam.isBlank() ? null
                : ChangeCursor.decode(cursorParam).requireNotExpired(clock.instant(), retention);
        // Le curseur suivant est calculé AVANT les lectures : une transaction encore ouverte est relue la fois suivante.
        ChangeCursor next = nextCursor();
        boolean full = since == null;
        UUID me = CurrentUser.requireId();
        User user = userRepository.findById(me).orElseThrow();
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("me", me)
                .addValue("site", user.getSite() == null ? null : user.getSite().getId())
                .addValue("full", full)
                .addValue("c", Timestamp.from(full ? EPOCH : since.at()));

        List<WorkOrderChange> workOrders = jdbc.query("""
                SELECT w.id, w.status, w.version
                FROM work_orders w
                JOIN work_order_assignments a ON a.work_order_id = w.id AND a.technician_id = :me
                     AND a.deleted_at IS NULL
                WHERE w.deleted_at IS NULL
                  AND ((:full AND w.status NOT IN ('CLOSED', 'CANCELLED'))
                    OR (NOT :full AND (w.changed_at >= :c OR a.changed_at >= :c
                        OR EXISTS (SELECT 1 FROM work_order_tasks x WHERE x.work_order_id = w.id AND x.changed_at >= :c)
                        OR EXISTS (SELECT 1 FROM work_order_lockout_steps x
                                   WHERE x.work_order_id = w.id AND x.changed_at >= :c)
                        OR EXISTS (SELECT 1 FROM work_order_labor x WHERE x.work_order_id = w.id AND x.changed_at >= :c)
                        OR EXISTS (SELECT 1 FROM work_order_parts x WHERE x.work_order_id = w.id AND x.changed_at >= :c)
                        OR EXISTS (SELECT 1 FROM attachments x WHERE x.work_order_id = w.id AND x.changed_at >= :c)
                        OR EXISTS (SELECT 1 FROM stock_movements x WHERE x.work_order_id = w.id AND x.changed_at >= :c)
                        OR EXISTS (SELECT 1 FROM sync_conflicts x WHERE x.work_order_id = w.id AND x.changed_at >= :c))))
                ORDER BY w.planned_start NULLS LAST, w.id
                """, p, (rs, i) -> new WorkOrderChange(rs.getObject("id", UUID.class),
                WorkOrderStatus.valueOf(rs.getString("status")), rs.getLong("version")));

        List<UUID> removedWorkOrders = full ? List.of() : ids("""
                SELECT t.entity_id AS id FROM sync_tombstones t
                WHERE t.entity = 'WORK_ORDER_ASSIGNMENT' AND t.user_id = :me AND t.changed_at >= :c
                  AND NOT EXISTS (SELECT 1 FROM work_order_assignments a
                                  WHERE a.work_order_id = t.entity_id AND a.technician_id = :me AND a.deleted_at IS NULL)
                UNION
                SELECT w.id FROM work_orders w
                JOIN work_order_assignments a ON a.work_order_id = w.id AND a.technician_id = :me
                WHERE w.deleted_at IS NOT NULL AND w.changed_at >= :c
                """, p);

        String inSite = "JOIN areas ar ON ar.id = e.area_id WHERE (CAST(:site AS uuid) IS NULL OR ar.site_id = :site)";
        List<UUID> equipmentIds = ids("SELECT e.id FROM equipment e " + inSite
                + " AND e.deleted_at IS NULL AND (:full OR e.changed_at >= :c)", p);
        List<UUID> removedEquipment = full ? List.of() : ids("SELECT e.id FROM equipment e " + inSite
                + " AND e.deleted_at IS NOT NULL AND e.changed_at >= :c", p);
        List<UUID> equipmentDetails = full ? List.of() : ids("SELECT e.id FROM equipment e " + inSite + """
                 AND e.deleted_at IS NULL AND (
                    EXISTS (SELECT 1 FROM meters m WHERE m.equipment_id = e.id AND m.changed_at >= :c)
                    OR EXISTS (SELECT 1 FROM equipment_documents d WHERE d.equipment_id = e.id AND d.changed_at >= :c)
                    OR EXISTS (SELECT 1 FROM equipment_parts ep WHERE ep.equipment_id = e.id AND ep.changed_at >= :c)
                    OR EXISTS (SELECT 1 FROM equipment_parts ep JOIN parts pa ON pa.id = ep.part_id
                               WHERE ep.equipment_id = e.id AND pa.changed_at >= :c)
                    OR EXISTS (SELECT 1 FROM sync_tombstones t
                               WHERE t.entity = 'EQUIPMENT_PART' AND t.parent_id = e.id AND t.changed_at >= :c)
                    OR EXISTS (SELECT 1 FROM work_orders w WHERE w.equipment_id = e.id AND w.changed_at >= :c))
                """, p);

        List<UUID> codeIds = ids("SELECT id FROM failure_codes WHERE deleted_at IS NULL AND (:full OR changed_at >= :c)", p);
        List<UUID> removedCodes = full ? List.of()
                : ids("SELECT id FROM failure_codes WHERE deleted_at IS NOT NULL AND changed_at >= :c", p);
        List<FailureCodeResponse> codes = codeIds.isEmpty() ? List.of()
                : failureCodeRepository.findAllById(codeIds).stream().map(FailureCodeResponse::from).toList();

        List<UUID> conflictIds = ids("""
                SELECT id FROM sync_conflicts WHERE technician_id = :me AND deleted_at IS NULL
                  AND ((:full AND status = 'OPEN') OR (NOT :full AND changed_at >= :c))
                """, p);
        List<ConflictSummary> conflicts = conflictIds.isEmpty() ? List.of()
                : conflictRepository.findAllById(conflictIds).stream().map(ConflictSummary::from).toList();

        return new SyncChanges(next.encode(), full, workOrders, removedWorkOrders,
                equipmentService.responses(equipmentIds), removedEquipment, equipmentDetails, codes, removedCodes,
                conflicts);
    }

    /** Début de la plus ancienne transaction ouverte sur la base, sinon l'heure de la base. */
    private ChangeCursor nextCursor() {
        Instant[] times = jdbc.getJdbcTemplate().queryForObject("""
                SELECT clock_timestamp() AS now,
                       (SELECT min(xact_start) FROM pg_stat_activity
                        WHERE datname = current_database() AND xact_start IS NOT NULL) AS oldest
                """, (rs, i) -> new Instant[] {rs.getTimestamp("now").toInstant(),
                rs.getTimestamp("oldest") == null ? null : rs.getTimestamp("oldest").toInstant()});
        return ChangeCursor.next(times[1], times[0]);
    }

    private List<UUID> ids(String sql, MapSqlParameterSource p) {
        return new ArrayList<>(jdbc.queryForList(sql, p, UUID.class));
    }
}
