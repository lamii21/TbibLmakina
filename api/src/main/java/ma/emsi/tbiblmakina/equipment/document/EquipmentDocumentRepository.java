package ma.emsi.tbiblmakina.equipment.document;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentDocumentRepository extends JpaRepository<EquipmentDocument, UUID> {

    @EntityGraph(attributePaths = "attachment")
    List<EquipmentDocument> findByEquipmentIdOrderByCreatedAtDesc(UUID equipmentId);

    @EntityGraph(attributePaths = "attachment")
    Optional<EquipmentDocument> findByIdAndEquipmentId(UUID id, UUID equipmentId);
}
