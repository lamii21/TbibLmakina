package ma.emsi.tbiblmakina.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.security.CurrentUser;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Notifications internes. Écrites dans la transaction de l'action métier : si l'action est
 * annulée, la notification aussi. Chaque utilisateur ne lit que les siennes.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Set<String> SORTABLE = Set.of("createdAt");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "createdAt");

    private final NotificationRepository repository;
    private final Clock clock;

    public record NotificationResponse(UUID id, NotificationType type, String entityType, UUID entityId,
            Map<String, Object> payload, Instant createdAt, Instant readAt) {

        static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getType(), n.getEntityType(), n.getEntityId(), n.getPayload(),
                    n.getCreatedAt(), n.getReadAt());
        }
    }

    /** Envoie la même notification à plusieurs destinataires (doublons et acteur courant ignorés). */
    public void notify(Collection<UUID> recipients, NotificationType type, String entityType, UUID entityId,
            Map<String, Object> payload) {
        UUID actor = CurrentUser.id().orElse(null);
        recipients.stream().distinct().filter(r -> !r.equals(actor))
                .forEach(r -> repository.save(new Notification(r, type, entityType, entityId, payload)));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> mine(boolean unreadOnly, Pageable pageable) {
        UUID me = CurrentUser.requireId();
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        return PageResponse.from(unreadOnly ? repository.findByRecipientIdAndReadAtIsNull(me, page)
                : repository.findByRecipientId(me, page), NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return repository.countByRecipientIdAndReadAtIsNull(CurrentUser.requireId());
    }

    @Transactional
    public NotificationResponse markRead(UUID id) {
        Notification notification = repository.findByIdAndRecipientId(id, CurrentUser.requireId())
                .orElseThrow(() -> ApiException.notFound("Notification", id));
        notification.markRead(clock.instant());
        repository.flush();
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead() {
        return repository.markAllRead(CurrentUser.requireId(), clock.instant());
    }
}
