package ma.emsi.tbiblmakina.meter;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeterReadingRepository extends JpaRepository<MeterReading, UUID> {

    Page<MeterReading> findByMeterId(UUID meterId, Pageable pageable);

    boolean existsByMeterId(UUID meterId);

    /** Relevé précédent (ou simultané) dans le temps. */
    Optional<MeterReading> findFirstByMeterIdAndReadAtLessThanEqualOrderByReadAtDesc(UUID meterId, Instant readAt);

    /** Relevé suivant dans le temps (cas d'une saisie antidatée). */
    Optional<MeterReading> findFirstByMeterIdAndReadAtGreaterThanOrderByReadAtAsc(UUID meterId, Instant readAt);
}
