package ma.emsi.tbiblmakina.attachment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.equipment.document.FileTypeDetector;
import ma.emsi.tbiblmakina.equipment.document.FileTypeDetector.FileType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.storage.FileStorage;
import ma.emsi.tbiblmakina.storage.StorageProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Photos et signatures des DI et OT, même mécanisme que les documents d'équipement (ADR 0006) :
 * type réel vérifié par les octets magiques (images PNG, JPEG, WebP uniquement), 20 Mo maximum,
 * SHA-256, stockage MinIO, lecture par URL signée de 10 minutes. Ajout seul (§7.1).
 */
@Service
@RequiredArgsConstructor
public class AttachmentUploadService {

    public static final long MAX_SIZE_BYTES = 20L * 1024 * 1024;

    private final AttachmentRepository repository;
    private final FileStorage fileStorage;
    private final StorageProperties storageProperties;
    private final Clock clock;

    public record AttachmentResponse(UUID id, AttachmentKind kind, String fileName, String contentType,
            long sizeBytes, UUID uploadedBy, Instant createdAt) {

        public static AttachmentResponse from(Attachment a) {
            return new AttachmentResponse(a.getId(), a.getKind(), a.getFileName(), a.getContentType(), a.getSizeBytes(),
                    a.getUploadedBy(), a.getCreatedAt());
        }
    }

    public record SignedUrl(String url, Instant expiresAt) {
    }

    /** Résultat d'un envoi : {@code replayed} vrai si l'id client désignait déjà cette pièce jointe (200). */
    public record Upload(AttachmentResponse attachment, boolean replayed) {
    }

    /**
     * Envoi rejoué par la file hors ligne du mobile (ADR 0014) : si {@code clientId} désigne déjà une pièce
     * jointe du même OT ou de la même DI, du même type et du même contenu (SHA-256), elle est renvoyée telle
     * quelle ; un même id avec un autre contenu ou une autre cible est refusé (409
     * {@code DATA_INTEGRITY_VIOLATION}). Vide si l'id est nul ou inconnu : l'appelant enregistre alors le fichier.
     */
    public Optional<Attachment> replay(UUID clientId, MultipartFile file, AttachmentKind kind, UUID workRequestId,
            UUID workOrderId) {
        if (clientId == null) {
            return Optional.empty();
        }
        return repository.findById(clientId).map(existing -> {
            boolean same = existing.getKind() == kind
                    && Objects.equals(existing.getWorkRequestId(), workRequestId)
                    && Objects.equals(existing.getWorkOrderId(), workOrderId)
                    && file != null && !file.isEmpty()
                    && existing.getChecksumSha256().equals(sha256(read(file)));
            if (!same) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Attachment id already used");
            }
            return existing;
        });
    }

    /** Image rattachée à une DI ; {@code clientId} (UUID v7) facultatif, fourni par le mobile. */
    public Attachment storeForWorkRequest(UUID workRequestId, MultipartFile file, AttachmentKind kind,
            UUID clientId) {
        return store("work-requests/" + workRequestId, file, kind, workRequestId, null, clientId);
    }

    /** Image rattachée à un OT ; {@code clientId} (UUID v7) facultatif, fourni par le mobile. */
    public Attachment storeForWorkOrder(UUID workOrderId, MultipartFile file, AttachmentKind kind, UUID clientId) {
        return store("work-orders/" + workOrderId, file, kind, null, workOrderId, clientId);
    }

    /** Photo d'une pièce du catalogue (EF-30) : rattachée par {@code parts.photo_attachment_id}. */
    public Attachment storeForPart(UUID partId, MultipartFile file) {
        return store("parts/" + partId, file, AttachmentKind.PHOTO, null, null, null);
    }

    public SignedUrl signedUrl(Attachment attachment) {
        String url = fileStorage.signedGetUrl(attachment.getStorageKey(), storageProperties.signedUrlTtl(),
                attachment.getFileName());
        return new SignedUrl(url, clock.instant().plus(storageProperties.signedUrlTtl()));
    }

    private Attachment store(String prefix, MultipartFile file, AttachmentKind kind, UUID workRequestId,
            UUID workOrderId, UUID clientId) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "The file is empty");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, ErrorCodes.FILE_TOO_LARGE,
                    "The file exceeds the maximum size of 20 MB", Map.of("maxSizeBytes", MAX_SIZE_BYTES));
        }
        byte[] content = read(file);
        FileType type = FileTypeDetector.detect(content)
                .filter(t -> t != FileType.PDF)
                .orElseThrow(() -> new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCodes.FILE_TYPE_NOT_ALLOWED,
                        "Only PNG, JPEG and WebP images are accepted"));
        UUID id = clientId != null ? clientId : UuidV7.generate();
        String key = prefix + "/" + id + "." + type.extension;
        fileStorage.put(key, content, type.contentType);
        String fileName = kind.name().toLowerCase() + "-" + id + "." + type.extension;
        return repository.saveAndFlush(new Attachment(id, key, fileName, type.contentType, content.length,
                sha256(content), kind, CurrentUser.id().orElse(null), workRequestId, workOrderId));
    }

    private static byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
