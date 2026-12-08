package ma.emsi.tbiblmakina.push;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.push.PushDevice.Platform;
import ma.emsi.tbiblmakina.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Enregistrement des téléphones pour les notifications push (EF-45, ADR 0014). Un jeton FCM n'appartient
 * qu'à un utilisateur à la fois : si un autre technicien se connecte sur le même téléphone, le jeton lui est
 * réattribué. Suppression logique (ADR 0003), jamais de jeton dans l'audit (c'est un secret d'appareil).
 */
@Service
@RequiredArgsConstructor
public class PushDeviceService {

    private final PushDeviceRepository repository;
    private final Clock clock;

    public record PushDeviceRequest(@NotBlank @Size(max = 512) String token, @NotNull Platform platform) {
    }

    public record PushDeviceUnregisterRequest(@NotBlank @Size(max = 512) String token) {
    }

    @Transactional
    public void register(PushDeviceRequest request) {
        UUID me = CurrentUser.requireId();
        Instant now = clock.instant();
        PushDevice existing = repository.findByToken(request.token()).orElse(null);
        if (existing != null && existing.getUserId().equals(me)) {
            existing.seen(request.platform(), now);
            return;
        }
        if (existing != null) {
            existing.markDeleted(now);
            repository.flush();
        }
        repository.save(new PushDevice(me, request.token(), request.platform(), now));
    }

    /** Déconnexion volontaire depuis le téléphone : seul le propriétaire du jeton peut le retirer. */
    @Transactional
    public void unregister(String token) {
        UUID me = CurrentUser.requireId();
        repository.findByToken(token).filter(d -> d.getUserId().equals(me))
                .ifPresent(d -> d.markDeleted(clock.instant()));
    }

    /** Déconnexion à distance (téléphone perdu, ENF-20) : plus aucun push pour cet utilisateur. */
    @Transactional
    public int removeAll(UUID userId) {
        Instant now = clock.instant();
        var devices = repository.findByUserId(userId);
        devices.forEach(d -> d.markDeleted(now));
        return devices.size();
    }

    /** FCM a déclaré le jeton invalide (application désinstallée, jeton renouvelé). */
    @Transactional
    public void forget(UUID deviceId) {
        repository.findById(deviceId).ifPresent(d -> d.markDeleted(clock.instant()));
    }
}
