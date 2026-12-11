package ma.emsi.tbiblmakina.sync;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Purge des traces de suppression plus vieilles que la rétention (30 jours, ADR 0015). Cohérente avec le 410 :
 * un curseur plus ancien est refusé, le mobile retélécharge tout et n'a donc plus besoin de ces traces.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SyncTombstonePurge {

    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    @Value("${app.sync.retention:30d}")
    private Duration retention;

    public int purge() {
        int deleted = jdbc.update("DELETE FROM sync_tombstones WHERE changed_at < :cutoff",
                new MapSqlParameterSource("cutoff", Timestamp.from(clock.instant().minus(retention))));
        if (deleted > 0) {
            log.info("{} traces de suppression de plus de {} jours purgées.", deleted, retention.toDays());
        }
        return deleted;
    }
}
