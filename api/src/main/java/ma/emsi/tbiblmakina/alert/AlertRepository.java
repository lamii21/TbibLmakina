package ma.emsi.tbiblmakina.alert;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlertRepository extends JpaRepository<Alert, UUID>, JpaSpecificationExecutor<Alert> {

    /** Alerte ouverte (NEW ou ACKNOWLEDGED) d'un compteur dans un sens : au plus une (index uq_alerts_open). */
    Optional<Alert> findByMeterIdAndTypeAndStatusIn(UUID meterId, AlertType type, Collection<AlertStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Alert a where a.id = :id")
    Optional<Alert> findByIdForUpdate(@Param("id") UUID id);

    long countByStatus(AlertStatus status);
}
