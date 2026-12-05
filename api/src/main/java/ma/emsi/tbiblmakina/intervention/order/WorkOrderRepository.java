package ma.emsi.tbiblmakina.intervention.order;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, UUID>, JpaSpecificationExecutor<WorkOrder> {

    @Override
    @EntityGraph(attributePaths = {"equipment", "equipment.area"})
    Page<WorkOrder> findAll(Specification<WorkOrder> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"equipment", "equipment.area", "equipment.area.site"})
    Optional<WorkOrder> findWithEquipmentById(UUID id);

    Optional<WorkOrder> findByWorkRequestId(UUID workRequestId);
}
