package ma.emsi.tbiblmakina.push;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PushDeviceRepository extends JpaRepository<PushDevice, UUID> {

    Optional<PushDevice> findByToken(String token);

    List<PushDevice> findByUserId(UUID userId);

    List<PushDevice> findByUserIdIn(java.util.Collection<UUID> userIds);
}
