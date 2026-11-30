package ma.emsi.tbiblmakina.area;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AreaRepository extends JpaRepository<Area, UUID> {

    boolean existsBySiteIdAndCodeIgnoreCase(UUID siteId, String code);

    boolean existsBySiteIdAndCodeIgnoreCaseAndIdNot(UUID siteId, String code, UUID id);

    boolean existsBySiteId(UUID siteId);

    boolean existsByParentId(UUID parentId);

    @EntityGraph(attributePaths = {"site", "parent"})
    @Query("""
            select a from Area a
            where (:siteId is null or a.site.id = :siteId)
              and (:type is null or a.type = :type)
              and (:parentId is null or a.parent.id = :parentId)
              and (:q is null
                   or lower(a.name) like lower(concat('%', cast(:q as string), '%'))
                   or lower(a.code) like lower(concat('%', cast(:q as string), '%')))
            """)
    Page<Area> search(@Param("siteId") UUID siteId, @Param("type") AreaType type,
            @Param("parentId") UUID parentId, @Param("q") String q, Pageable pageable);

    /** Équipements actifs rattachés (table gérée par le futur module Équipements). */
    @Query(value = "select exists(select 1 from equipment e where e.area_id = :areaId and e.deleted_at is null)",
            nativeQuery = true)
    boolean hasEquipment(@Param("areaId") UUID areaId);
}
