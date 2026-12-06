package ma.emsi.tbiblmakina.telemetry;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * Abonnement MQTT à la télémétrie des machines (EI-15, ADR 0012). Session persistante, QoS 1 :
 * le message est acquitté quand {@link #messageArrived} rend la main, donc après la validation de
 * la transaction ; une erreur technique (base indisponible) lève une exception, le client se
 * déconnecte et le broker redélivre le message à la reconnexion. Un message invalide est acquitté
 * et journalisé. L'API démarre sans broker et réessaie toutes les 10 s (§8).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.telemetry.mqtt.enabled", havingValue = "true", matchIfMissing = true)
public class MqttTelemetrySubscriber implements SmartLifecycle, MqttCallback {

    private static final String PREFIX = "tbiblmakina/equipment/";
    private static final String SUFFIX = "/telemetry";

    private final TelemetryPipeline pipeline;
    private final TelemetryProperties.Mqtt config;
    private final ObjectMapper objectMapper;
    private final ScheduledExecutorService retry = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "mqtt-connect");
        t.setDaemon(true);
        return t;
    });
    private volatile MqttAsyncClient client;
    private volatile boolean running;

    public MqttTelemetrySubscriber(TelemetryPipeline pipeline, TelemetryProperties properties,
            ObjectMapper objectMapper) {
        this.pipeline = pipeline;
        this.config = properties.getMqtt();
        this.objectMapper = objectMapper;
    }

    @Override
    public void start() {
        running = true;
        try {
            client = new MqttAsyncClient(config.getUrl(), config.getClientId(), new MemoryPersistence());
            client.setCallback(this);
        } catch (MqttException e) {
            log.error("Invalid MQTT configuration {}: telemetry disabled", config.getUrl(), e);
            return;
        }
        retry.execute(this::connect);
    }

    private void connect() {
        if (!running) {
            return;
        }
        MqttConnectionOptions options = new MqttConnectionOptions();
        options.setCleanStart(false);
        options.setSessionExpiryInterval(config.getSessionExpiry().toSeconds());
        options.setAutomaticReconnect(true);
        options.setAutomaticReconnectDelay(1, (int) Math.max(1, config.getReconnectDelay().toSeconds()));
        if (config.getUsername() != null && !config.getUsername().isBlank()) {
            options.setUserName(config.getUsername());
            options.setPassword(config.getPassword() == null ? new byte[0]
                    : config.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        try {
            client.connect(options).waitForCompletion(10_000);
        } catch (MqttException e) {
            log.warn("MQTT broker {} unreachable ({}): retrying in {}", config.getUrl(), e.getMessage(),
                    config.getReconnectDelay());
            retry.schedule(this::connect, config.getReconnectDelay().toMillis(), TimeUnit.MILLISECONDS);
        }
    }

    @Override
    public void connectComplete(boolean reconnect, String serverUri) {
        try {
            client.subscribe(config.getTopic(), 1);
            log.info("MQTT {} to {}, subscribed to {}", reconnect ? "reconnected" : "connected", serverUri,
                    config.getTopic());
        } catch (MqttException e) {
            log.error("MQTT subscription to {} failed", config.getTopic(), e);
        }
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        String deviceKey = deviceKey(topic);
        if (deviceKey == null) {
            log.warn("Unexpected MQTT topic {}: ignored", topic);
            return;
        }
        TelemetryMessage payload;
        try {
            payload = objectMapper.readValue(message.getPayload(), TelemetryMessage.class);
        } catch (JsonProcessingException e) {
            log.warn("Invalid telemetry from {}: {}", deviceKey, e.getOriginalMessage());
            return;
        } catch (java.io.IOException e) {
            log.warn("Unreadable telemetry from {}", deviceKey, e);
            return;
        }
        TelemetryIngestService.Result result = pipeline.handle(deviceKey, payload);
        if (result.status() == TelemetryIngestService.Status.REJECTED
                || result.status() == TelemetryIngestService.Status.UNKNOWN_EQUIPMENT) {
            log.warn("Telemetry from {} {}: {}", deviceKey, result.status(), result.reason());
        }
    }

    /** Segment {code ou qrToken} du topic, nul si le topic n'a pas la forme attendue. */
    static String deviceKey(String topic) {
        if (topic == null || !topic.startsWith(PREFIX) || !topic.endsWith(SUFFIX)) {
            return null;
        }
        String key = topic.substring(PREFIX.length(), topic.length() - SUFFIX.length());
        return key.isEmpty() || key.contains("/") || key.length() > 64 ? null : key;
    }

    @Override
    public void disconnected(MqttDisconnectResponse response) {
        log.warn("MQTT disconnected: {}", response.getReasonString());
    }

    @Override
    public void mqttErrorOccurred(MqttException exception) {
        log.warn("MQTT error", exception);
    }

    @Override
    public void deliveryComplete(IMqttToken token) {
        // abonnement seul : rien n'est publié
    }

    @Override
    public void authPacketArrived(int reasonCode, MqttProperties properties) {
        // pas d'authentification étendue
    }

    @Override
    public void stop() {
        running = false;
        retry.shutdownNow();
        MqttAsyncClient c = client;
        if (c != null) {
            try {
                if (c.isConnected()) {
                    c.disconnect().waitForCompletion(5_000);
                }
                c.close();
            } catch (MqttException e) {
                log.debug("MQTT close", e);
            }
        }
        pipeline.flushAll();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    public boolean isConnected() {
        MqttAsyncClient c = client;
        return c != null && c.isConnected();
    }
}
