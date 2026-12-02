package ma.emsi.tbiblmakina.equipment;

import jakarta.persistence.criteria.Join;
import java.util.Locale;
import java.util.UUID;
import ma.emsi.tbiblmakina.area.Area;
import org.springframework.data.jpa.domain.Specification;

/** Filtres combinables de la liste des équipements (EF-01). */
final class EquipmentSpecifications {

    private EquipmentSpecifications() {
    }

    record Filter(UUID siteId, UUID areaId, Criticality criticality, EquipmentStatus status,
            EquipmentFamily family, UUID parentId, String q) {
    }

    static Specification<Equipment> matches(Filter f) {
        return Specification.where(inSite(f.siteId())).and(inArea(f.areaId()))
                .and(equal("criticality", f.criticality())).and(equal("status", f.status()))
                .and(equal("family", f.family())).and(childOf(f.parentId())).and(text(f.q()));
    }

    private static Specification<Equipment> inSite(UUID siteId) {
        return siteId == null ? null : (root, query, cb) -> cb.equal(root.get("area").get("site").get("id"), siteId);
    }

    /** Un atelier inclut les équipements de ses lignes. */
    private static Specification<Equipment> inArea(UUID areaId) {
        if (areaId == null) {
            return null;
        }
        return (root, query, cb) -> {
            Join<Equipment, Area> area = root.join("area");
            Join<Area, Area> parent = area.join("parent", jakarta.persistence.criteria.JoinType.LEFT);
            return cb.or(cb.equal(area.get("id"), areaId), cb.equal(parent.get("id"), areaId));
        };
    }

    private static Specification<Equipment> equal(String attribute, Object value) {
        return value == null ? null : (root, query, cb) -> cb.equal(root.get(attribute), value);
    }

    private static Specification<Equipment> childOf(UUID parentId) {
        return parentId == null ? null : (root, query, cb) -> cb.equal(root.get("parent").get("id"), parentId);
    }

    private static Specification<Equipment> text(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("code")), pattern),
                cb.like(cb.lower(root.get("name")), pattern),
                cb.like(cb.lower(root.get("brand")), pattern),
                cb.like(cb.lower(root.get("model")), pattern),
                cb.like(cb.lower(root.get("serialNumber")), pattern));
    }
}
