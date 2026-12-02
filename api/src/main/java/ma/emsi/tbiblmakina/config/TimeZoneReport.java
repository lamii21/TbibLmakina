package ma.emsi.tbiblmakina.config;

import java.time.Clock;
import java.time.ZoneId;
import java.time.zone.ZoneRulesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Trace au démarrage la configuration des fuseaux : horloge applicative (UTC), fuseau par défaut
 * de la JVM et version de la base tz embarquée dans le JRE. Le décalage d'Africa/Casablanca
 * change selon les années (heure légale, Ramadan) : une base tz périmée fausserait l'affichage
 * et l'interprétation des dates locales (import CSV).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimeZoneReport implements ApplicationRunner {

    static final ZoneId ORGANIZATION_ZONE = ZoneId.of("Africa/Casablanca");

    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        String tzdb = ZoneRulesProvider.getVersions(ORGANIZATION_ZONE.getId()).lastKey();
        log.info("Time zones: clock={}, JVM default={}, tzdb={}, {} offset now={}", clock.getZone(),
                ZoneId.systemDefault(), tzdb, ORGANIZATION_ZONE,
                ORGANIZATION_ZONE.getRules().getOffset(clock.instant()));
    }
}
