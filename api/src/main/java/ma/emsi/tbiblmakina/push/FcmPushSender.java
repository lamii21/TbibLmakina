package ma.emsi.tbiblmakina.push;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * Envoi par l'API HTTP v1 de Firebase Cloud Messaging, avec le compte de service du projet Firebase
 * ({@code FIREBASE_CREDENTIALS_FILE}). Le SDK firebase-admin n'est pas utilisé : il tire Firestore et gRPC,
 * inutiles ici ; google-auth-library suffit pour obtenir le jeton OAuth2.
 */
@Slf4j
class FcmPushSender implements PushSender {

    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

    private final GoogleCredentials credentials;
    private final URI endpoint;
    private final ObjectMapper objectMapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    FcmPushSender(Path credentialsFile, ObjectMapper objectMapper) throws IOException {
        try (InputStream in = Files.newInputStream(credentialsFile)) {
            ServiceAccountCredentials account = ServiceAccountCredentials.fromStream(in);
            this.credentials = account.createScoped(List.of(SCOPE));
            this.endpoint = URI.create("https://fcm.googleapis.com/v1/projects/" + account.getProjectId()
                    + "/messages:send");
        }
        this.objectMapper = objectMapper;
    }

    @Override
    public Outcome send(String deviceToken, PushMessage message) {
        try {
            credentials.refreshIfExpired();
            HttpRequest request = HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + credentials.getAccessToken().getTokenValue())
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(FcmMessages.body(deviceToken, message))))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            Outcome outcome = FcmMessages.outcome(response.statusCode(), response.body());
            if (outcome == Outcome.FAILED) {
                log.warn("FCM refused a push: HTTP {}", response.statusCode());
            }
            return outcome;
        } catch (IOException e) {
            log.warn("FCM unreachable: {}", e.getMessage());
            return Outcome.FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Outcome.FAILED;
        }
    }

    @Override
    public boolean enabled() {
        return true;
    }
}
