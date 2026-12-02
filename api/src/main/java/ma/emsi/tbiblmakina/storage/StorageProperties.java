package ma.emsi.tbiblmakina.storage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Stockage objet compatible S3 (MinIO), {@code app.storage.*}.
 *
 * <p>{@code endpoint} sert aux appels de l'API (réseau Docker interne, ex. http://minio:9000).
 * {@code publicEndpoint} sert uniquement à signer les URL remises au navigateur ou au téléphone :
 * la signature couvre le nom d'hôte, il doit donc être joignable depuis le client (ADR 0006).
 */
@Validated
@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
        @NotNull URI endpoint,
        @NotNull URI publicEndpoint,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        @NotBlank String bucket,
        @NotBlank String region,
        @NotNull Duration signedUrlTtl) {
}
