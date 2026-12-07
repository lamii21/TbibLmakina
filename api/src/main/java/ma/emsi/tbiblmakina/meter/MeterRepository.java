package ma.emsi.tbiblmakina.meter;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeterRepository extends JpaRepository<Meter, UUID> {

    List<Meter> findByEquipmentIdOrderByNameAsc(UUID equipmentId);

    boolean existsByEquipmentIdAndNameIgnoreCase(UUID equipmentId, String name);

    boolean existsByEquipmentIdAndNameIgnoreCaseAndIdNot(UUID equipmentId, String name, UUID id);

    @Query("select count(m) > 0 from Meter m where m.equipmentId = :equipmentId and m.telemetryKey = :key and m.id <> :id")
    boolean existsOtherWithTelemetryKey(@Param("equipmentId") UUID equipmentId, @Param("key") String key,
            @Param("id") UUID id);

    /** Compteurs reliés à la télémétrie d'un équipement (ADR 0012). */
    List<Meter> findByEquipmentIdAndTelemetryKeyNotNull(UUID equipmentId);

    /**
     * Verrou pessimiste pendant l'enregistrement d'un relevé : deux saisies simultanées sur le
     * même compteur sont sérialisées, sinon la règle « ne recule pas » pourrait être contournée.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Meter m where m.id = :id")
    Optional<Meter> findByIdForUpdate(@Param("id") UUID id);

    /** Compteur identifié par (code équipement, nom), insensible à la casse : import CSV. */
    @Query(value = """
            SELECT m.* FROM meters m JOIN equipment e ON e.id = m.equipment_id
            WHERE lower(e.code) = lower(:equipmentCode) AND lower(m.name) = lower(:meterName)
              AND m.deleted_at IS NULL AND e.deleted_at IS NULL
            """, nativeQuery = true)
    Optional<Meter> findByEquipmentCodeAndName(@Param("equipmentCode") String equipmentCode,
            @Param("meterName") String meterName);
}
