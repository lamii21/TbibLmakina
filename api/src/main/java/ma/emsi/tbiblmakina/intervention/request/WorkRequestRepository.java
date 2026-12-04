package ma.emsi.tbiblmakina.intervention.request;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.Priority;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface WorkRequestRepository extends JpaRepository<WorkRequest, UUID>, JpaSpecificationExecutor<WorkRequest> {

    @Override
    @EntityGraph(attributePaths = {"equipment", "equipment.area"})
    Page<WorkRequest> findAll(Specification<WorkRequest> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"equipment", "equipment.area", "equipment.area.site"})
    Optional<WorkRequest> findWithEquipmentById(UUID id);

    /** Filtres de la boîte de réception et du suivi opérateur. */
    record Filter(Set<WorkRequestStatus> statuses, UUID equipmentId, Set<Priority> urgencies, String q,
            UUID requestedBy) {

        Specification<WorkRequest> toSpecification() {
            return (root, query, cb) -> {
                List<Predicate> p = new ArrayList<>();
                if (statuses != null && !statuses.isEmpty()) {
                    p.add(root.get("status").in(statuses));
                }
                if (urgencies != null && !urgencies.isEmpty()) {
                    p.add(root.get("urgency").in(urgencies));
                }
                if (equipmentId != null) {
                    p.add(cb.equal(root.get("equipment").get("id"), equipmentId));
                }
                if (requestedBy != null) {
                    p.add(cb.equal(root.get("requestedBy"), requestedBy));
                }
                if (q != null && !q.isBlank()) {
                    String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                    p.add(cb.or(cb.like(cb.lower(root.get("number")), like),
                            cb.like(cb.lower(root.get("description")), like),
                            cb.like(cb.lower(root.get("equipment").get("code")), like),
                            cb.like(cb.lower(root.get("equipment").get("name")), like)));
                }
                return cb.and(p.toArray(Predicate[]::new));
            };
        }
    }
}
