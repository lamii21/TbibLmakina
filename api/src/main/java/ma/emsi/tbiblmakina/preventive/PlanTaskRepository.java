package ma.emsi.tbiblmakina.preventive;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanTaskRepository extends JpaRepository<PlanTask, UUID> {

    List<PlanTask> findByPlanIdOrderByPositionAsc(UUID planId);

    List<PlanTask> findByPlanIdInOrderByPositionAsc(Collection<UUID> planIds);
}
