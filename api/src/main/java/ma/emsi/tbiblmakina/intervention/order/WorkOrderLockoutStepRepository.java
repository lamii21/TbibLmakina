package ma.emsi.tbiblmakina.intervention.order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderLockoutStepRepository extends JpaRepository<WorkOrderLockoutStep, UUID> {

    List<WorkOrderLockoutStep> findByWorkOrderIdOrderByPositionAsc(UUID workOrderId);

    Optional<WorkOrderLockoutStep> findByIdAndWorkOrderId(UUID id, UUID workOrderId);

    boolean existsByWorkOrderId(UUID workOrderId);
}
