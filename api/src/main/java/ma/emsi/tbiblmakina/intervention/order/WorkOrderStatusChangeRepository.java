package ma.emsi.tbiblmakina.intervention.order;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderStatusChangeRepository extends JpaRepository<WorkOrderStatusChange, UUID> {

    List<WorkOrderStatusChange> findByWorkOrderIdOrderByChangedAtAscCreatedAtAsc(UUID workOrderId);
}
