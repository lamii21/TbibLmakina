package ma.emsi.tbiblmakina.intervention.order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderTaskRepository extends JpaRepository<WorkOrderTask, UUID> {

    List<WorkOrderTask> findByWorkOrderIdOrderByPositionAsc(UUID workOrderId);

    Optional<WorkOrderTask> findByIdAndWorkOrderId(UUID id, UUID workOrderId);

    long countByWorkOrderId(UUID workOrderId);

    long countByWorkOrderIdAndDoneFalse(UUID workOrderId);
}
