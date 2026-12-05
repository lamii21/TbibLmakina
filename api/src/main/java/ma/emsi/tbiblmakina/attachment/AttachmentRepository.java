package ma.emsi.tbiblmakina.attachment;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    List<Attachment> findByWorkRequestIdOrderByCreatedAtAsc(UUID workRequestId);

    List<Attachment> findByWorkOrderIdOrderByCreatedAtAsc(UUID workOrderId);

    long countByWorkRequestId(UUID workRequestId);

    boolean existsByWorkOrderIdAndKind(UUID workOrderId, AttachmentKind kind);

    boolean existsByWorkOrderIdAndKindIn(UUID workOrderId, Collection<AttachmentKind> kinds);
}
