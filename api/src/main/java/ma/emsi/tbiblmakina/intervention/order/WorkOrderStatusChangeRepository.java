package ma.emsi.tbiblmakina.intervention.order;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderStatusChangeRepository extends JpaRepository<WorkOrderStatusChange, UUID> {

    List<WorkOrderStatusChange> findByWorkOrderIdOrderByChangedAtAscCreatedAtAsc(UUID workOrderId);

    /** Transitions faites sur une version au moins égale à {@code version} (synchro, ADR 0015). */
    List<WorkOrderStatusChange> findByWorkOrderIdAndWorkOrderVersionGreaterThanEqual(UUID workOrderId, Long version);

    java.util.Optional<WorkOrderStatusChange> findFirstByWorkOrderIdOrderByChangedAtDescCreatedAtDesc(UUID workOrderId);
}
