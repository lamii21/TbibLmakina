package ma.emsi.tbiblmakina.intervention.order;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, UUID>, JpaSpecificationExecutor<WorkOrder> {

    @Override
    @EntityGraph(attributePaths = {"equipment", "equipment.area"})
    Page<WorkOrder> findAll(Specification<WorkOrder> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"equipment", "equipment.area", "equipment.area.site"})
    Optional<WorkOrder> findWithEquipmentById(UUID id);

    Optional<WorkOrder> findByWorkRequestId(UUID workRequestId);

    /** Un autre OT préventif du même plan est-il ouvert ? (réouverture, ADR 0010) */
    @Query("""
            select count(w) > 0 from WorkOrder w
            where w.preventivePlanId = :planId and w.id <> :id and w.type = ma.emsi.tbiblmakina.intervention.order.WorkOrderType.PREVENTIVE
              and w.status in (ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.NEW,
                               ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.PLANNED,
                               ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.IN_PROGRESS,
                               ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus.WAITING_PARTS)
            """)
    boolean existsOtherOpenPreventive(@Param("planId") UUID planId, @Param("id") UUID id);
}
