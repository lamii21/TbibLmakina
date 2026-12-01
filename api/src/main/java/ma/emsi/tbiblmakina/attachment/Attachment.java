package ma.emsi.tbiblmakina.attachment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/**
 * Métadonnées d'un fichier stocké dans MinIO (le contenu n'est jamais en base).
 * Partagé par les documents d'équipement (EF-03) et, plus tard, les DI/OT (photos, signatures).
 */
@Entity
@Table(name = "attachments")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Attachment extends BaseEntity {

    @Column(name = "storage_key", nullable = false, length = 500, updatable = false)
    private String storageKey;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "checksum_sha256", length = 64)
    private String checksumSha256;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private AttachmentKind kind;

    @Column(name = "uploaded_by")
    private UUID uploadedBy;

    public Attachment(UUID id, String storageKey, String fileName, String contentType, long sizeBytes,
            String checksumSha256, AttachmentKind kind, UUID uploadedBy) {
        assignId(id);
        this.storageKey = storageKey;
        this.fileName = fileName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.checksumSha256 = checksumSha256;
        this.kind = kind;
        this.uploadedBy = uploadedBy;
    }
}
