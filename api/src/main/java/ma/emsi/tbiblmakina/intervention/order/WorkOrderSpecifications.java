package ma.emsi.tbiblmakina.intervention.order;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import ma.emsi.tbiblmakina.intervention.Priority;
import org.springframework.data.jpa.domain.Specification;

/** Filtres de la liste des OT (DataTable, Kanban, planning). */
public final class WorkOrderSpecifications {

    private WorkOrderSpecifications() {
    }

    /** Critères de recherche ; tous facultatifs. */
    public record Filter(
            Set<WorkOrderStatus> statuses,
            UUID equipmentId,
            UUID technicianId,
            Set<Priority> priorities,
            Set<WorkOrderType> types,
            String q,
            Instant plannedFrom,
            Instant plannedTo,
            Boolean unscheduled,
            UUID workRequestId) {
    }

    /**
     * @param onlyAssignedTo si non nul, restreint aux OT affectés à cet utilisateur (règle « les siens »)
     */
    public static Specification<WorkOrder> matches(Filter f, UUID onlyAssignedTo) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (onlyAssignedTo != null) {
                p.add(assignedTo(root, query, cb, onlyAssignedTo));
            }
            if (f.technicianId() != null) {
                p.add(assignedTo(root, query, cb, f.technicianId()));
            }
            if (f.statuses() != null && !f.statuses().isEmpty()) {
                p.add(root.get("status").in(f.statuses()));
            }
            if (f.priorities() != null && !f.priorities().isEmpty()) {
                p.add(root.get("priority").in(f.priorities()));
            }
            if (f.types() != null && !f.types().isEmpty()) {
                p.add(root.get("type").in(f.types()));
            }
            if (f.equipmentId() != null) {
                p.add(cb.equal(root.get("equipment").get("id"), f.equipmentId()));
            }
            if (f.workRequestId() != null) {
                p.add(cb.equal(root.get("workRequestId"), f.workRequestId()));
            }
            if (f.plannedFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.get("plannedStart"), f.plannedFrom()));
            }
            if (f.plannedTo() != null) {
                p.add(cb.lessThan(root.get("plannedStart"), f.plannedTo()));
            }
            if (Boolean.TRUE.equals(f.unscheduled())) {
                p.add(cb.isNull(root.get("plannedStart")));
            }
            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("number")), like),
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("equipment").get("code")), like),
                        cb.like(cb.lower(root.get("equipment").get("name")), like)));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    private static Predicate assignedTo(jakarta.persistence.criteria.Root<WorkOrder> root,
            jakarta.persistence.criteria.CriteriaQuery<?> query, jakarta.persistence.criteria.CriteriaBuilder cb,
            UUID technicianId) {
        Subquery<UUID> sub = query.subquery(UUID.class);
        var a = sub.from(WorkOrderAssignment.class);
        sub.select(a.get("workOrderId")).where(cb.equal(a.get("technicianId"), technicianId));
        return root.get("id").in(sub);
    }
}
