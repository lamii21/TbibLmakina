package ma.emsi.tbiblmakina.telemetry;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Rétention de la télémétrie (ADR 0012) : suppression <strong>physique</strong> des relevés IoT
 * plus vieux que {@code app.telemetry.retention} (90 jours), par lots de 5 000, exception assumée à
 * l'ADR 0003. Les relevés manuels et CSV, ceux qui figent un OT préventif et ceux qui déclenchent ou
 * résolvent une alerte sont conservés. Purge aussi les messages traités de plus d'une heure.
 */
@Slf4j
@Service
public class TelemetryRetentionService {

    static final int BATCH_SIZE = 5_000;

    private final NamedParameterJdbcTemplate jdbc;
    private final TelemetryProperties properties;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public TelemetryRetentionService(NamedParameterJdbcTemplate jdbc, TelemetryProperties properties, Clock clock,
            PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.properties = properties;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    /** Supprime les relevés IoT expirés ; renvoie le nombre de relevés supprimés. */
    public long purgeReadings() {
        Instant cutoff = clock.instant().minus(properties.getRetention());
        MapSqlParameterSource params = new MapSqlParameterSource("cutoff", Timestamp.from(cutoff))
                .addValue("batch", BATCH_SIZE);
        long total = 0;
        int deleted;
        do {
            Integer count = transaction.execute(status -> jdbc.update("""
                    DELETE FROM meter_readings WHERE id IN (
                        SELECT r.id FROM meter_readings r
                        WHERE r.source = 'IOT' AND r.read_at < :cutoff
                          AND NOT EXISTS (SELECT 1 FROM work_orders w WHERE w.completion_reading_id = r.id)
                          AND NOT EXISTS (SELECT 1 FROM alerts a
                                          WHERE a.raised_reading_id = r.id OR a.resolved_reading_id = r.id)
                        LIMIT :batch)
                    """, params));
            deleted = count == null ? 0 : count;
            total += deleted;
        } while (deleted == BATCH_SIZE);
        if (total > 0) {
            log.info("Telemetry retention: {} IoT readings older than {} deleted", total, cutoff);
        }
        return total;
    }

    /** Oublie les messages traités depuis plus de {@code inbox-retention} (1 h). */
    public int purgeInbox() {
        Instant cutoff = clock.instant().minus(properties.getInboxRetention());
        Integer count = transaction.execute(status -> jdbc.update(
                "DELETE FROM telemetry_inbox WHERE received_at < :cutoff",
                new MapSqlParameterSource("cutoff", Timestamp.from(cutoff))));
        return count == null ? 0 : count;
    }
}
