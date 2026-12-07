package ma.emsi.tbiblmakina.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Purge des relevés IoT de plus de 90 jours, relevés manuels et liés conservés (ADR 0012). */
class TelemetryRetentionIT extends TelemetryTestSupport {

    @Autowired
    private TelemetryRetentionService retention;

    @Test
    void oldIotReadingsArePurgedButManualAndLinkedReadingsAreKept() throws Exception {
        Machine machine = machine(manager());
        Instant old = Instant.now().minus(100, ChronoUnit.DAYS);
        UUID oldIot = insertReading(machine.temperature(), "45", old, "IOT");
        UUID oldIot2 = insertReading(machine.temperature(), "46", old.plusSeconds(60), "IOT");
        UUID oldManual = insertReading(machine.temperature(), "44", old.plusSeconds(120), "MANUAL");
        UUID oldAlertReading = insertReading(machine.temperature(), "85", old.plusSeconds(180), "IOT");
        UUID recentIot = insertReading(machine.temperature(), "47", Instant.now().minus(89, ChronoUnit.DAYS), "IOT");
        jdbcTemplate.update("""
                INSERT INTO alerts (id, equipment_id, meter_id, type, status, threshold, trigger_value, peak_value,
                                    last_value, raised_at, last_value_at, resolved_at, raised_reading_id)
                VALUES (?, ?, ?, 'THRESHOLD_HIGH', 'RESOLVED', 80, 85, 85, 70, ?, ?, ?, ?)
                """, UuidV7.generate(), machine.equipmentId(), machine.temperature(),
                Timestamp.from(old.plusSeconds(180)), Timestamp.from(old.plusSeconds(600)),
                Timestamp.from(old.plusSeconds(600)), oldAlertReading);

        assertThat(retention.purgeReadings()).isGreaterThanOrEqualTo(2);

        assertThat(exists(oldIot)).isFalse();
        assertThat(exists(oldIot2)).isFalse();
        assertThat(exists(oldManual)).isTrue();
        assertThat(exists(oldAlertReading)).isTrue();
        assertThat(exists(recentIot)).isTrue();
    }

    @Test
    void processedMessagesAreForgottenAfterOneHour() {
        UUID old = UuidV7.generate();
        UUID recent = UuidV7.generate();
        jdbcTemplate.update("INSERT INTO telemetry_inbox (message_id, received_at) VALUES (?, ?), (?, ?)",
                old, Timestamp.from(Instant.now().minus(2, ChronoUnit.HOURS)),
                recent, Timestamp.from(Instant.now().minus(10, ChronoUnit.MINUTES)));

        assertThat(retention.purgeInbox()).isGreaterThanOrEqualTo(1);

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM telemetry_inbox WHERE message_id IN (?, ?)",
                Integer.class, old, recent)).isEqualTo(1);
    }

    private UUID insertReading(UUID meterId, String value, Instant at, String source) {
        UUID id = UuidV7.generate();
        jdbcTemplate.update("""
                INSERT INTO meter_readings (id, meter_id, value, read_at, source) VALUES (?, ?, ?::numeric, ?, ?)
                """, id, meterId, value, Timestamp.from(at), source);
        return id;
    }

    private boolean exists(UUID readingId) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM meter_readings WHERE id = ?", Integer.class,
                readingId) == 1;
    }
}
