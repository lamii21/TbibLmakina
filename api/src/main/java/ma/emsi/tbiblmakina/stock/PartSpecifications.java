package ma.emsi.tbiblmakina.stock;

import java.util.Locale;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.Criticality;
import org.springframework.data.jpa.domain.Specification;

/** Filtres combinables du catalogue (EF-30). */
final class PartSpecifications {

    private PartSpecifications() {
    }

    record Filter(String q, PartCategory category, String warehouse, Boolean belowMinimum, Criticality criticality,
            String abcClass, UUID equipmentId) {
    }

    static Specification<Part> matches(Filter f) {
        return Specification.where(text(f.q())).and(equal("category", f.category()))
                .and(equal("warehouse", blankToNull(f.warehouse()))).and(equal("criticality", f.criticality()))
                .and(equal("abcClass", blankToNull(f.abcClass()))).and(belowMinimum(f.belowMinimum()))
                .and(compatibleWith(f.equipmentId()));
    }

    private static Specification<Part> equal(String attribute, Object value) {
        return value == null ? null : (root, query, cb) -> cb.equal(root.get(attribute), value);
    }

    /** Sous le seuil : disponible (physique − réservé) strictement inférieur au seuil minimum. */
    private static Specification<Part> belowMinimum(Boolean below) {
        if (below == null) {
            return null;
        }
        return (root, query, cb) -> {
            var available = cb.diff(root.<java.math.BigDecimal>get("quantityOnHand"),
                    root.<java.math.BigDecimal>get("quantityReserved"));
            var isBelow = cb.and(cb.gt(root.get("minStock"), 0), cb.lt(available, root.get("minStock")));
            return below ? isBelow : cb.not(isBelow);
        };
    }

    private static Specification<Part> compatibleWith(UUID equipmentId) {
        if (equipmentId == null) {
            return null;
        }
        return (root, query, cb) -> {
            var sub = query.subquery(Integer.class);
            var link = sub.from(EquipmentPart.class);
            sub.select(cb.literal(1)).where(cb.equal(link.get("id").get("partId"), root.get("id")),
                    cb.equal(link.get("id").get("equipmentId"), equipmentId));
            return cb.exists(sub);
        };
    }

    private static Specification<Part> text(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("reference")), pattern),
                cb.like(cb.lower(root.get("name")), pattern));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
