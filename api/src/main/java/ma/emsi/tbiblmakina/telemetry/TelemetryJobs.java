package ma.emsi.tbiblmakina.telemetry;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tâches périodiques de la télémétrie (ADR 0012) ; coupées avec {@code app.scheduling.enabled=false}. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class TelemetryJobs {

    private final TelemetryPipeline pipeline;
    private final TelemetryRetentionService retention;

    /** Minutes des machines qui se sont tues. */
    @Scheduled(fixedDelayString = "${app.telemetry.sweep-interval-ms:30000}", initialDelay = 30_000)
    public void sweep() {
        try {
            pipeline.sweep();
        } catch (RuntimeException e) {
            log.warn("Telemetry sweep failed", e);
        }
    }

    @Scheduled(fixedDelayString = "${app.telemetry.inbox-purge-interval-ms:600000}", initialDelay = 60_000)
    public void purgeInbox() {
        try {
            retention.purgeInbox();
        } catch (RuntimeException e) {
            log.warn("Telemetry inbox purge failed", e);
        }
    }

    /** Chaque nuit, heure de l'usine. */
    @Scheduled(cron = "${app.telemetry.retention-cron:0 30 3 * * *}", zone = "${app.telemetry.zone:Africa/Casablanca}")
    public void purgeReadings() {
        try {
            retention.purgeReadings();
        } catch (RuntimeException e) {
            log.warn("Telemetry retention failed", e);
        }
    }
}
