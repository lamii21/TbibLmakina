package ma.emsi.tbiblmakina.equipment;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentRepository extends JpaRepository<Equipment, UUID>, JpaSpecificationExecutor<Equipment> {

    @Override
    @EntityGraph(attributePaths = {"area", "area.site", "area.parent", "parent", "supplier"})
    Page<Equipment> findAll(Specification<Equipment> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"area", "area.site", "area.parent", "parent", "supplier"})
    Optional<Equipment> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"area", "area.site", "area.parent", "parent", "supplier"})
    Optional<Equipment> findByQrToken(String qrToken);

    @EntityGraph(attributePaths = {"area", "area.site", "area.parent"})
    List<Equipment> findAllByIdIn(Collection<UUID> ids);

    /** Équipements de l'arbre (EF-01) ; le parent n'est lu que par son id (pas de chargement). */
    @EntityGraph(attributePaths = {"area"})
    @Query("select e from Equipment e where (:siteId is null or e.area.site.id = :siteId)")
    List<Equipment> findForTree(@Param("siteId") UUID siteId);

    /** Lecture sous verrou (statut piloté par les interventions, ADR 0009). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Equipment e where e.id = :id")
    Optional<Equipment> findLockedById(@Param("id") UUID id);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    boolean existsByParentId(UUID parentId);

    /** Identifiants de tous les descendants actifs (sous-ensembles, à toute profondeur). */
    @Query(value = """
            WITH RECURSIVE sub AS (
                SELECT id FROM equipment WHERE parent_id = :id AND deleted_at IS NULL
                UNION ALL
                SELECT e.id FROM equipment e JOIN sub ON e.parent_id = sub.id WHERE e.deleted_at IS NULL
            )
            SELECT id FROM sub
            """, nativeQuery = true)
    List<UUID> findDescendantIds(@Param("id") UUID id);

    /** Déplace des sous-ensembles avec leur machine (même zone que le parent). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE equipment SET area_id = :areaId, updated_at = :now, version = version + 1
            WHERE id IN (:ids)
            """, nativeQuery = true)
    int moveToArea(@Param("ids") Collection<UUID> ids, @Param("areaId") UUID areaId, @Param("now") Instant now);

    /** DI ou OT actifs rattachés : l'équipement ne peut plus être supprimé (RESOURCE_IN_USE). */
    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM work_requests WHERE equipment_id = :id AND deleted_at IS NULL)
                OR EXISTS (SELECT 1 FROM work_orders WHERE equipment_id = :id AND deleted_at IS NULL)
                OR EXISTS (SELECT 1 FROM preventive_plans WHERE equipment_id = :id AND deleted_at IS NULL)
            """, nativeQuery = true)
    boolean hasMaintenanceRecords(@Param("id") UUID id);

    /** Les compteurs suivent la suppression logique de leur équipement. */
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE meters SET deleted_at = :now WHERE equipment_id = :id AND deleted_at IS NULL",
            nativeQuery = true)
    int softDeleteMeters(@Param("id") UUID id, @Param("now") Instant now);

    /** Les documents suivent la suppression logique de leur équipement (les fichiers restent dans MinIO). */
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE equipment_documents SET deleted_at = :now WHERE equipment_id = :id AND deleted_at IS NULL",
            nativeQuery = true)
    int softDeleteDocuments(@Param("id") UUID id, @Param("now") Instant now);
}
