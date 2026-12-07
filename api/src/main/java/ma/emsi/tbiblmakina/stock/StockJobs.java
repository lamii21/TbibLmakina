package ma.emsi.tbiblmakina.stock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tâches périodiques du stock ; coupées avec {@code app.scheduling.enabled=false} (tests). */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class StockJobs {

    private final StockAnalyticsService analytics;

    /** Classement ABC recalculé chaque nuit (EF-34) : la consommation de la veille entre dans les 12 mois. */
    @Scheduled(cron = "${app.stock.abc-cron:0 30 2 * * *}", zone = "Africa/Casablanca")
    public void refreshAbc() {
        int parts = analytics.refreshAbcClasses();
        log.info("Classement ABC recalculé pour {} pièces.", parts);
    }
}
