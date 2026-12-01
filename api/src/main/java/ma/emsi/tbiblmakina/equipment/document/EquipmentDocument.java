package ma.emsi.tbiblmakina.equipment.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.attachment.Attachment;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** Document attaché à un équipement : notice, schéma, photo, consigne de sécurité (EF-03). */
@Entity
@Table(name = "equipment_documents")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EquipmentDocument extends BaseEntity {

    @Column(name = "equipment_id", nullable = false, updatable = false)
    private UUID equipmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attachment_id", nullable = false, updatable = false)
    private Attachment attachment;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 10)
    private DocumentType docType;

    @Column(nullable = false, length = 200)
    private String title;

    public EquipmentDocument(UUID equipmentId, Attachment attachment, DocumentType docType, String title) {
        this.equipmentId = equipmentId;
        this.attachment = attachment;
        this.docType = docType;
        this.title = title;
    }
}
