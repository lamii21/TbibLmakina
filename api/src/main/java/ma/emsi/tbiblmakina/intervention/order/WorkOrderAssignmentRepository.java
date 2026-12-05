package ma.emsi.tbiblmakina.intervention.order;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderAssignmentRepository extends JpaRepository<WorkOrderAssignment, UUID> {

    List<WorkOrderAssignment> findByWorkOrderId(UUID workOrderId);

    List<WorkOrderAssignment> findByWorkOrderIdIn(Collection<UUID> workOrderIds);

    boolean existsByWorkOrderIdAndTechnicianId(UUID workOrderId, UUID technicianId);
}
