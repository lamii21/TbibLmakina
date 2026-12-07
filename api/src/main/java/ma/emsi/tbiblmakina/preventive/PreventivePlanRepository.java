package ma.emsi.tbiblmakina.preventive;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PreventivePlanRepository extends JpaRepository<PreventivePlan, UUID>,
        JpaSpecificationExecutor<PreventivePlan> {

    List<PreventivePlan> findByEquipmentIdOrderByNameAsc(UUID equipmentId);

    List<PreventivePlan> findByActiveTrueOrderByNameAsc();

    /** Plans actifs qui dépendent d'un compteur (réévalués quand le compteur avance). */
    List<PreventivePlan> findByMeterIdAndActiveTrue(UUID meterId);

    /**
     * Verrou pessimiste pendant la génération (ADR 0010) : deux générations simultanées pour le
     * même plan sont sérialisées ; la seconde voit l'OT ouvert créé par la première.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PreventivePlan p where p.id = :id")
    Optional<PreventivePlan> findByIdForUpdate(@Param("id") UUID id);
}
