package ma.emsi.tbiblmakina.telemetry;

import java.math.BigDecimal;
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Réglages de la télémétrie MQTT, des alertes et de la rétention (ADR 0011, 0012). */
@Getter
@Setter
@ConfigurationProperties("app.telemetry")
public class TelemetryProperties {

    private final Mqtt mqtt = new Mqtt();

    /** Retour sous le seuil d'au moins cette valeur avant résolution automatique (ADR 0011). */
    private BigDecimal alertHysteresis = new BigDecimal("2");

    /** Relevés IoT conservés (ADR 0012) ; les relevés manuels et liés ne sont jamais purgés. */
    private Duration retention = Duration.ofDays(90);

    /** Messages traités gardés pour détecter une redélivrance QoS 1. */
    private Duration inboxRetention = Duration.ofHours(1);

    /** Une minute est close quand ce délai est écoulé après sa fin, même sans nouveau message. */
    private Duration sweepGrace = Duration.ofSeconds(10);

    @Getter
    @Setter
    public static class Mqtt {
        private boolean enabled = true;
        private String url = "tcp://localhost:1883";
        private String username;
        private String password;
        private String clientId = "tbiblmakina-api";
        private String topic = "tbiblmakina/equipment/+/telemetry";
        /** Session persistante : le broker garde les messages pendant un redémarrage de l'API. */
        private Duration sessionExpiry = Duration.ofHours(1);
        private Duration reconnectDelay = Duration.ofSeconds(10);
    }
}
