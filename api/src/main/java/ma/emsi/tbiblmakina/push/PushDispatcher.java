package ma.emsi.tbiblmakina.push;

import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.tbiblmakina.notification.NotificationsCreated;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Pousse sur les téléphones les notifications utiles au terrain (EF-45), une fois la transaction métier
 * validée (jamais pour une affectation annulée par un rollback). L'envoi se fait sur un fil à part : un FCM
 * lent ou injoignable ne retarde jamais la réponse de l'API. Un jeton déclaré invalide par FCM est oublié.
 */
@Slf4j
@Component
public class PushDispatcher {

    private final PushSender sender;
    private final PushDeviceRepository deviceRepository;
    private final PushDeviceService deviceService;
    private final UserRepository userRepository;
    private final ExecutorService executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(500), r -> {
                Thread t = new Thread(r, "push-dispatcher");
                t.setDaemon(true);
                return t;
            }, new ThreadPoolExecutor.DiscardOldestPolicy());

    public PushDispatcher(PushSender sender, PushDeviceRepository deviceRepository, PushDeviceService deviceService,
            UserRepository userRepository) {
        this.sender = sender;
        this.deviceRepository = deviceRepository;
        this.deviceService = deviceService;
        this.userRepository = userRepository;
    }

    @TransactionalEventListener(fallbackExecution = true)
    public void onNotificationsCreated(NotificationsCreated event) {
        if (!sender.enabled() || event.recipients().isEmpty()) {
            return;
        }
        executor.execute(() -> deliver(event));
    }

    private void deliver(NotificationsCreated event) {
        try {
            Map<UUID, String> languages = userRepository.findAllById(event.recipients()).stream()
                    .collect(Collectors.toMap(User::getId, User::getPreferredLanguage, (a, b) -> a));
            Map<UUID, java.util.Optional<PushMessage>> messages = event.recipients().stream().distinct()
                    .collect(Collectors.toMap(Function.identity(), r -> PushTexts.of(event.type(), event.entityId(),
                            event.payload(), languages.getOrDefault(r, "fr"))));
            for (PushDevice device : deviceRepository.findByUserIdIn(event.recipients())) {
                messages.getOrDefault(device.getUserId(), java.util.Optional.empty()).ifPresent(message -> {
                    if (sender.send(device.getToken(), message) == PushSender.Outcome.INVALID_TOKEN) {
                        deviceService.forget(device.getId());
                    }
                });
            }
        } catch (RuntimeException e) {
            log.warn("Push delivery failed: {}", e.getMessage());
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}
