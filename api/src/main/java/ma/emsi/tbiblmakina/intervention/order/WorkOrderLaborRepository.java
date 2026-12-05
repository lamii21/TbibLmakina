package ma.emsi.tbiblmakina.intervention.order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderLaborRepository extends JpaRepository<WorkOrderLabor, UUID> {

    List<WorkOrderLabor> findByWorkOrderIdOrderByStartedAtAsc(UUID workOrderId);

    Optional<WorkOrderLabor> findFirstByWorkOrderIdAndTechnicianIdAndFinishedAtIsNull(UUID workOrderId, UUID technicianId);

    boolean existsByWorkOrderIdAndFinishedAtIsNull(UUID workOrderId);

    boolean existsByWorkOrderIdAndFinishedAtIsNotNull(UUID workOrderId);
}
