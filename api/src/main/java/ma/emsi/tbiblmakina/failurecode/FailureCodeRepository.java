package ma.emsi.tbiblmakina.failurecode;

import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FailureCodeRepository extends JpaRepository<FailureCode, UUID> {

    @Query("""
            select f from FailureCode f
            where (:type is null or f.type = :type)
              and (:family is null or f.equipmentFamily is null or f.equipmentFamily = :family)
            order by f.type, f.code
            """)
    List<FailureCode> search(@Param("type") FailureCodeType type, @Param("family") EquipmentFamily family);

    boolean existsByTypeAndCodeIgnoreCase(FailureCodeType type, String code);

    boolean existsByTypeAndCodeIgnoreCaseAndIdNot(FailureCodeType type, String code, UUID id);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM work_requests WHERE symptom_code_id = :id AND deleted_at IS NULL)
                OR EXISTS (SELECT 1 FROM work_orders WHERE deleted_at IS NULL
                           AND (symptom_code_id = :id OR cause_code_id = :id OR remedy_code_id = :id))
            """, nativeQuery = true)
    boolean isReferenced(@Param("id") UUID id);
}
