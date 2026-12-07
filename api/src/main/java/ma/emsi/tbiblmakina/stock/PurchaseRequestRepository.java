package ma.emsi.tbiblmakina.stock;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, UUID>,
        JpaSpecificationExecutor<PurchaseRequest> {

    Optional<PurchaseRequest> findFirstByPartIdAndStatusIn(UUID partId, Collection<PurchaseRequestStatus> statuses);
}
