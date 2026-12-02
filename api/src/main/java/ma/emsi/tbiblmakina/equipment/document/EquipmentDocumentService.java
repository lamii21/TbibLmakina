package ma.emsi.tbiblmakina.equipment.document;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.Attachment;
import ma.emsi.tbiblmakina.attachment.AttachmentKind;
import ma.emsi.tbiblmakina.attachment.AttachmentRepository;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.equipment.document.FileTypeDetector.FileType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.storage.FileStorage;
import ma.emsi.tbiblmakina.storage.StorageProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Documents d'équipement (EF-03). Le fichier est vérifié (type réel, taille), envoyé dans MinIO,
 * puis référencé en base ; la lecture passe par une URL signée de courte durée.
 */
@Service
@RequiredArgsConstructor
public class EquipmentDocumentService {

    public static final long MAX_SIZE_BYTES = 20L * 1024 * 1024;

    private final EquipmentDocumentRepository documentRepository;
    private final AttachmentRepository attachmentRepository;
    private final EquipmentRepository equipmentRepository;
    private final FileStorage fileStorage;
    private final StorageProperties storageProperties;
    private final AuditService auditService;
    private final Clock clock;

    public record SignedUrl(String url, Instant expiresAt) {
    }

    @Transactional(readOnly = true)
    public List<EquipmentDocumentResponse> list(UUID equipmentId) {
        requireEquipment(equipmentId);
        return documentRepository.findByEquipmentIdOrderByCreatedAtDesc(equipmentId).stream()
                .map(EquipmentDocumentResponse::from).toList();
    }

    @Transactional
    public EquipmentDocumentResponse upload(UUID equipmentId, MultipartFile file, DocumentType docType, String title) {
        requireEquipment(equipmentId);
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "The file is empty");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw tooLarge();
        }
        byte[] content = read(file);
        FileType type = FileTypeDetector.detect(content).orElseThrow(() -> new ApiException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCodes.FILE_TYPE_NOT_ALLOWED,
                "Only PDF, PNG, JPEG and WebP files are accepted"));

        UUID attachmentId = UuidV7.generate();
        String key = "equipment/" + equipmentId + "/" + attachmentId + "." + type.extension;
        String fileName = safeFileName(file.getOriginalFilename(), type);
        fileStorage.put(key, content, type.contentType);

        Attachment attachment = attachmentRepository.save(new Attachment(attachmentId, key, fileName, type.contentType,
                content.length, sha256(content), docType == DocumentType.PHOTO ? AttachmentKind.PHOTO
                        : AttachmentKind.DOCUMENT, CurrentUser.id().orElse(null)));
        String effectiveTitle = title == null || title.isBlank() ? fileName : title.trim();
        if (effectiveTitle.length() > 200) {
            effectiveTitle = effectiveTitle.substring(0, 200);
        }
        EquipmentDocument document = documentRepository.saveAndFlush(
                new EquipmentDocument(equipmentId, attachment, docType, effectiveTitle));
        auditService.record("EquipmentDocument", document.getId(), AuditAction.CREATE,
                Map.of("equipmentId", equipmentId, "docType", docType, "fileName", fileName, "size", content.length));
        return EquipmentDocumentResponse.from(document);
    }

    @Transactional(readOnly = true)
    public SignedUrl signedUrl(UUID equipmentId, UUID documentId) {
        EquipmentDocument document = find(equipmentId, documentId);
        String url = fileStorage.signedGetUrl(document.getAttachment().getStorageKey(),
                storageProperties.signedUrlTtl(), document.getAttachment().getFileName());
        return new SignedUrl(url, clock.instant().plus(storageProperties.signedUrlTtl()));
    }

    /** Suppression logique : l'objet reste dans MinIO (traçabilité, ADR 0003). */
    @Transactional
    public void delete(UUID equipmentId, UUID documentId) {
        EquipmentDocument document = find(equipmentId, documentId);
        document.markDeleted(clock.instant());
        auditService.record("EquipmentDocument", documentId, AuditAction.DELETE,
                Map.of("equipmentId", equipmentId, "title", document.getTitle()));
    }

    private EquipmentDocument find(UUID equipmentId, UUID documentId) {
        return documentRepository.findByIdAndEquipmentId(documentId, equipmentId)
                .orElseThrow(() -> ApiException.notFound("EquipmentDocument", documentId));
    }

    private void requireEquipment(UUID equipmentId) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw ApiException.notFound("Equipment", equipmentId);
        }
    }

    static ApiException tooLarge() {
        return new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, ErrorCodes.FILE_TOO_LARGE,
                "The file exceeds the maximum size of 20 MB", Map.of("maxSizeBytes", MAX_SIZE_BYTES));
    }

    /** Nom d'origine nettoyé (pas de chemin ni de caractères de contrôle), extension imposée par le type réel. */
    static String safeFileName(String original, FileType type) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").trim();
        int dot = name.lastIndexOf('.');
        String base = dot >= 0 ? name.substring(0, dot) : name;
        if (base.isBlank()) {
            base = "document";
        }
        if (base.length() > 200) {
            base = base.substring(0, 200);
        }
        return base + "." + type.extension;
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
