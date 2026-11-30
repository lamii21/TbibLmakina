package ma.emsi.tbiblmakina.user;

import jakarta.persistence.criteria.Join;
import java.util.Locale;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import org.springframework.data.jpa.domain.Specification;

/** Filtres de recherche des utilisateurs (combinables). */
final class UserSpecifications {

    private UserSpecifications() {
    }

    static Specification<User> matches(String q, RoleCode role, UUID siteId, Boolean active) {
        return Specification.where(text(q)).and(hasRole(role)).and(inSite(siteId)).and(isActive(active));
    }

    private static Specification<User> text(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("email")), pattern),
                cb.like(cb.lower(root.get("firstName")), pattern),
                cb.like(cb.lower(root.get("lastName")), pattern));
    }

    private static Specification<User> hasRole(RoleCode role) {
        if (role == null) {
            return null;
        }
        return (root, query, cb) -> {
            query.distinct(true);
            Join<User, Role> roles = root.join("roles");
            return cb.equal(roles.get("code"), role);
        };
    }

    private static Specification<User> inSite(UUID siteId) {
        return siteId == null ? null : (root, query, cb) -> cb.equal(root.get("site").get("id"), siteId);
    }

    private static Specification<User> isActive(Boolean active) {
        return active == null ? null : (root, query, cb) -> cb.equal(root.get("active"), active);
    }
}
