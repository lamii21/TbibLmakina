package ma.emsi.tbiblmakina.stock;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    Page<StockMovement> findByPartId(UUID partId, Pageable pageable);

    List<StockMovement> findByWorkOrderIdOrderByOccurredAtAsc(UUID workOrderId);
}
