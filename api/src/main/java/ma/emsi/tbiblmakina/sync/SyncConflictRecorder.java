package ma.emsi.tbiblmakina.sync;

import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.order.WorkOrder;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Enregistre un conflit de synchronisation dans la transaction de la saisie (ADR 0015) : la saisie du mobile est
 * conservée, les responsables du site sont notifiés et la réponse porte l'en-tête {@value #CONFLICT_HEADER} (id du
 * conflit) pour que le mobile l'affiche. Un rejeu de la même opération retrouve le conflit existant.
 */
@Component
@RequiredArgsConstructor
public class SyncConflictRecorder {

    /** En-tête de réponse : un id par conflit créé ou retrouvé par la requête. */
    public static final String CONFLICT_HEADER = "X-Sync-Conflict";
    /** En-tête de réponse : {@code SUPERSEDED} quand une transition du mobile est sans objet (serveur plus avancé). */
    public static final String OUTCOME_HEADER = "X-Sync-Outcome";

    private final SyncConflictRepository repository;
    private final NotificationService notificationService;
    private final UserDirectory userDirectory;
    private final AuditService auditService;

    /** Ce que le mobile voulait écrire et ce que le serveur contenait. */
    public record Draft(UUID taskId, UUID operationId, ConflictKind kind, String field, Object baseValue,
            Object mobileValue, Object serverValue, Map<String, Object> payload) {

        public static Draft field(UUID taskId, UUID operationId, ConflictKind kind, String field, Object base,
                Object mobile, Object server) {
            return new Draft(taskId, operationId, kind, field, base, mobile, server, Map.of());
        }
    }

    public SyncConflict record(WorkOrder wo, Draft d) {
        Optional<SyncConflict> existing = d.operationId() == null ? Optional.empty()
                : d.field() == null ? repository.findByOperationIdAndFieldIsNull(d.operationId())
                : repository.findByOperationIdAndField(d.operationId(), d.field());
        SyncConflict conflict = existing.orElseGet(() -> create(wo, d));
        header(CONFLICT_HEADER, conflict.getId().toString());
        return conflict;
    }

    private SyncConflict create(WorkOrder wo, Draft d) {
        SyncConflict conflict = repository.saveAndFlush(new SyncConflict(wo.getId(), d.taskId(), CurrentUser.requireId(),
                d.operationId(), d.kind(), d.field(), text(d.baseValue()), text(d.mobileValue()), text(d.serverValue()),
                d.payload()));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("number", wo.getNumber());
        payload.put("equipmentCode", wo.getEquipment().getCode());
        payload.put("kind", d.kind().name());
        if (d.field() != null) {
            payload.put("field", d.field());
        }
        notificationService.notify(userDirectory.managersOfSite(wo.getEquipment().getArea().getSite().getId()),
                NotificationType.SYNC_CONFLICT, "SyncConflict", conflict.getId(), payload);
        auditService.record("WorkOrder", wo.getId(), AuditAction.UPDATE,
                Map.of("syncConflict", conflict.getId(), "kind", d.kind().name()));
        return conflict;
    }

    /** Transition du mobile sans effet : le serveur est déjà plus avancé (« la plus avancée gagne »). */
    public static void superseded() {
        header(OUTCOME_HEADER, "SUPERSEDED");
    }

    static String text(Object value) {
        return value == null ? null : value.toString();
    }

    private static void header(String name, String value) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletResponse response = attributes.getResponse();
            if (response != null) {
                response.addHeader(name, value);
            }
        }
    }
}
