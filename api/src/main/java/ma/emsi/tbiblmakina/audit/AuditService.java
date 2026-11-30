package ma.emsi.tbiblmakina.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Écrit dans audit_log (table en ajout seul, immuable par trigger).
 * S'exécute dans la transaction de l'appelant : si l'opération est annulée, sa trace aussi.
 * Ne jamais y mettre de secret (mot de passe, jeton).
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public void record(String entityType, UUID entityId, AuditAction action, Map<String, ?> changes) {
        record(entityType, entityId, action, CurrentUser.id().orElse(null), changes, null);
    }

    public void record(String entityType, UUID entityId, AuditAction action, UUID actorId,
            Map<String, ?> changes, String ipAddress) {
        jdbcTemplate.update("""
                        INSERT INTO audit_log (id, entity_type, entity_id, action, actor_id, occurred_at, changes, ip_address)
                        VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
                        """,
                UuidV7.generate(), entityType, entityId, action.name(), actorId,
                Timestamp.from(clock.instant()), toJson(changes), ipAddress);
    }

    private String toJson(Map<String, ?> changes) {
        if (changes == null || changes.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(changes);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize audit changes", e);
        }
    }
}
