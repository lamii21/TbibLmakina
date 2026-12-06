package ma.emsi.tbiblmakina.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.function.BooleanSupplier;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.user.User;
import org.eclipse.paho.mqttv5.client.MqttClient;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.utility.DockerImageName;

/**
 * Réception réelle de la télémétrie par MQTT (EI-15, ADR 0012) : conteneur Mosquitto 2, abonnement
 * de l'API activé, publication QoS 1 par un client de test, redélivrance ignorée.
 */
class MqttTelemetryIT extends TelemetryTestSupport {

    static final GenericContainer<?> MOSQUITTO = new GenericContainer<>(DockerImageName.parse("eclipse-mosquitto:2"))
            .withCopyToContainer(Transferable.of("listener 1883\nallow_anonymous true\n"),
                    "/mosquitto/config/mosquitto.conf")
            .withExposedPorts(1883)
            .waitingFor(Wait.forListeningPort());

    @DynamicPropertySource
    static void mqtt(DynamicPropertyRegistry registry) {
        MOSQUITTO.start();
        registry.add("app.telemetry.mqtt.enabled", () -> "true");
        registry.add("app.telemetry.mqtt.url", () -> "tcp://" + MOSQUITTO.getHost() + ":" + MOSQUITTO.getMappedPort(1883));
        registry.add("app.telemetry.mqtt.username", () -> "");
        registry.add("app.telemetry.mqtt.client-id", () -> "tbiblmakina-api-it");
        registry.add("app.telemetry.mqtt.reconnect-delay", () -> "1s");
    }

    @Autowired
    private MqttTelemetrySubscriber subscriber;

    private MqttClient publisher;

    @BeforeEach
    void connectPublisher() throws Exception {
        waitUntil(subscriber::isConnected, Duration.ofSeconds(20));
        Thread.sleep(500); // abonnement envoyé dans connectComplete
        publisher = new MqttClient("tcp://" + MOSQUITTO.getHost() + ":" + MOSQUITTO.getMappedPort(1883),
                "it-publisher-" + UuidV7.generate(), new MemoryPersistence());
        MqttConnectionOptions options = new MqttConnectionOptions();
        options.setCleanStart(true);
        publisher.connect(options);
    }

    @AfterEach
    void disconnectPublisher() throws Exception {
        if (publisher != null && publisher.isConnected()) {
            publisher.disconnect();
            publisher.close();
        }
    }

    @Test
    void telemetryPublishedOnTheBrokerUpdatesTheMeterAndARedeliveryIsIgnored() throws Exception {
        User manager = manager();
        Machine machine = machine(manager);
        reading(manager, machine.hours(), "500", Instant.now().minus(1, ChronoUnit.HOURS));

        String messageId = UuidV7.generate().toString();
        String payload = """
                {"messageId":"%s","ts":"%s","running":true,"runHoursDelta":2.5,"cyclesDelta":4,"temperature":47.2,
                 "firmware":"sim-1"}
                """.formatted(messageId, Instant.now().minusSeconds(5));
        publish("tbiblmakina/equipment/" + machine.code() + "/telemetry", payload);
        publish("tbiblmakina/equipment/" + machine.code() + "/telemetry", payload); // redélivrance simulée
        publish("tbiblmakina/equipment/" + machine.code() + "/telemetry", "not json");
        publish("tbiblmakina/equipment/UNKNOWN-MACHINE/telemetry", payload.replace(messageId,
                UuidV7.generate().toString()));

        waitUntil(() -> currentValue(machine.temperature()) != null, Duration.ofSeconds(15));
        Thread.sleep(1_000); // laisse passer le doublon
        assertThat(currentValue(machine.hours())).isEqualByComparingTo(new BigDecimal("502.5"));
        assertThat(currentValue(machine.temperature())).isEqualByComparingTo(new BigDecimal("47.2"));
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM telemetry_inbox WHERE message_id = ?::uuid",
                Integer.class, messageId)).isEqualTo(1);
    }

    @Test
    void topicKeyExtraction() {
        assertThat(MqttTelemetrySubscriber.deviceKey("tbiblmakina/equipment/CAS-PRS-01/telemetry")).isEqualTo("CAS-PRS-01");
        assertThat(MqttTelemetrySubscriber.deviceKey("tbiblmakina/equipment//telemetry")).isNull();
        assertThat(MqttTelemetrySubscriber.deviceKey("other/CAS-PRS-01/telemetry")).isNull();
    }

    private void publish(String topic, String payload) throws Exception {
        MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
        message.setQos(1);
        publisher.publish(topic, message);
    }

    private static void waitUntil(BooleanSupplier condition, Duration timeout) throws InterruptedException {
        Instant deadline = Instant.now().plus(timeout);
        while (!condition.getAsBoolean()) {
            if (Instant.now().isAfter(deadline)) {
                throw new AssertionError("Condition not met within " + timeout);
            }
            Thread.sleep(200);
        }
    }
}
