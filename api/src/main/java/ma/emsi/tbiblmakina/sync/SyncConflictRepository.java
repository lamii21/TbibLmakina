package ma.emsi.tbiblmakina.sync;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SyncConflictRepository extends JpaRepository<SyncConflict, UUID>,
        JpaSpecificationExecutor<SyncConflict> {

    Optional<SyncConflict> findByOperationIdAndField(UUID operationId, String field);

    Optional<SyncConflict> findByOperationIdAndFieldIsNull(UUID operationId);

    List<SyncConflict> findByWorkOrderIdOrderByCreatedAtAsc(UUID workOrderId);
}
