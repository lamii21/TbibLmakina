package ma.emsi.tbiblmakina.intervention;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.stereotype.Component;

/** Résout en une requête les noms des personnes citées dans les réponses DI / OT. */
@Component
@RequiredArgsConstructor
public class UserDirectory {

    private final UserRepository userRepository;

    /** Personne citée dans une réponse (jamais l'entité complète). */
    public record PersonRef(UUID id, String name) {
    }

    public Map<UUID, PersonRef> resolve(Collection<UUID> ids) {
        Map<UUID, PersonRef> result = new HashMap<>();
        var wanted = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (wanted.isEmpty()) {
            return result;
        }
        for (User user : userRepository.findAllById(wanted)) {
            result.put(user.getId(), new PersonRef(user.getId(), user.fullName()));
        }
        return result;
    }

    /** Responsables maintenance actifs du site (ou sans site : tous les sites). */
    public List<UUID> managersOfSite(UUID siteId) {
        return userRepository.findActiveWithRole(RoleCode.MAINTENANCE_MANAGER).stream()
                .filter(u -> u.getSite() == null || u.getSite().getId().equals(siteId))
                .map(User::getId).toList();
    }

    public static PersonRef ref(Map<UUID, PersonRef> people, UUID id) {
        return id == null ? null : people.getOrDefault(id, new PersonRef(id, null));
    }
}
