package ma.emsi.tbiblmakina.stock;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartRepository extends JpaRepository<Part, UUID>, JpaSpecificationExecutor<Part> {

    boolean existsByReferenceIgnoreCase(String reference);

    boolean existsByReferenceIgnoreCaseAndIdNot(String reference, UUID id);

    Optional<Part> findByReferenceIgnoreCase(String reference);

    /** Verrou de la pièce : tout mouvement et toute réservation passent par lui (ADR 0013). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Part p where p.id = :id")
    Optional<Part> findByIdForUpdate(@Param("id") UUID id);

    @Query("select distinct p.warehouse from Part p where p.warehouse is not null order by p.warehouse")
    List<String> findWarehouses();
}
