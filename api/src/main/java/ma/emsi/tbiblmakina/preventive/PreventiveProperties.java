package ma.emsi.tbiblmakina.preventive;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Réglages du module préventif ({@code app.preventive}).
 *
 * @param generationInterval intervalle entre deux passages de la génération (15 min ; 1 min en démo)
 * @param initialDelay délai avant le premier passage après le démarrage
 */
@ConfigurationProperties("app.preventive")
public record PreventiveProperties(Duration generationInterval, Duration initialDelay) {

    public PreventiveProperties {
        if (generationInterval == null || generationInterval.isNegative() || generationInterval.isZero()) {
            generationInterval = Duration.ofMinutes(15);
        }
        if (initialDelay == null || initialDelay.isNegative()) {
            initialDelay = Duration.ofSeconds(30);
        }
    }
}
