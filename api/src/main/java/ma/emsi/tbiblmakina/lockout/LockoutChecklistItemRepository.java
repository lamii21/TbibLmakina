package ma.emsi.tbiblmakina.lockout;

import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LockoutChecklistItemRepository extends JpaRepository<LockoutChecklistItem, UUID> {

    List<LockoutChecklistItem> findAllByOrderByPositionAsc();

    /** Étapes actives applicables à une famille (étapes génériques comprises). */
    @Query("""
            select i from LockoutChecklistItem i
            where i.active = true and (i.equipmentFamily is null or i.equipmentFamily = :family)
            order by i.position
            """)
    List<LockoutChecklistItem> findApplicable(@Param("family") EquipmentFamily family);
}
