package ma.emsi.tbiblmakina.push;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Notifications push (EF-45, ADR 0014). Avec {@code FIREBASE_CREDENTIALS_FILE} (compte de service Firebase) :
 * envoi FCM. Sans lui, ou si le fichier est illisible : aucun push, l'API démarre et fonctionne normalement.
 */
@Slf4j
@Configuration
class PushConfig {

    @Bean
    PushSender pushSender(@Value("${app.push.fcm.credentials-file:}") String credentialsFile,
            ObjectMapper objectMapper) {
        if (credentialsFile == null || credentialsFile.isBlank()) {
            log.info("Push notifications disabled: FIREBASE_CREDENTIALS_FILE is not set");
            return new NoopPushSender();
        }
        try {
            FcmPushSender sender = new FcmPushSender(Path.of(credentialsFile), objectMapper);
            log.info("Push notifications enabled (Firebase Cloud Messaging)");
            return sender;
        } catch (IOException | RuntimeException e) {
            log.error("Push notifications disabled: cannot read the Firebase credentials ({})", e.getMessage());
            return new NoopPushSender();
        }
    }
}
