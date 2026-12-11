package ma.emsi.tbiblmakina.sync;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tâches périodiques de la synchronisation ; coupées avec {@code app.scheduling.enabled=false} (tests). */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SyncJobs {

    private final SyncTombstonePurge purge;

    @Scheduled(cron = "${app.sync.purge-cron:0 45 3 * * *}", zone = "Africa/Casablanca")
    public void purgeTombstones() {
        purge.purge();
    }
}
