package ma.emsi.tbiblmakina.stock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderPartRepository extends JpaRepository<WorkOrderPart, UUID> {

    Optional<WorkOrderPart> findByWorkOrderIdAndPartId(UUID workOrderId, UUID partId);

    List<WorkOrderPart> findByWorkOrderId(UUID workOrderId);
}
