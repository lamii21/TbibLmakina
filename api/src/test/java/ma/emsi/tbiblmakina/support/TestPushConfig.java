package ma.emsi.tbiblmakina.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Les tests d'intégration enregistrent les notifications push au lieu de les envoyer à FCM. */
@TestConfiguration(proxyBeanMethods = false)
public class TestPushConfig {

    @Bean
    @Primary
    RecordingPushSender recordingPushSender() {
        return new RecordingPushSender();
    }
}
