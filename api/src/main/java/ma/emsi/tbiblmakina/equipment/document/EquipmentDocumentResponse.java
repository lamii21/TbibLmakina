package ma.emsi.tbiblmakina.equipment.document;

import java.time.Instant;
import java.util.UUID;

public record EquipmentDocumentResponse(
        UUID id,
        UUID equipmentId,
        DocumentType docType,
        String title,
        String fileName,
        String contentType,
        long sizeBytes,
        Instant createdAt) {

    static EquipmentDocumentResponse from(EquipmentDocument d) {
        return new EquipmentDocumentResponse(d.getId(), d.getEquipmentId(), d.getDocType(), d.getTitle(),
                d.getAttachment().getFileName(), d.getAttachment().getContentType(), d.getAttachment().getSizeBytes(),
                d.getCreatedAt());
    }
}
