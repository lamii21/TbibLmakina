package ma.emsi.tbiblmakina.push;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.push.PushDeviceService.PushDeviceRequest;
import ma.emsi.tbiblmakina.push.PushDeviceService.PushDeviceUnregisterRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Téléphone de l'utilisateur connecté pour les notifications push (EF-45). */
@RestController
@RequestMapping("/api/me/push-device")
@RequiredArgsConstructor
@Tag(name = "Notifications push")
public class PushDeviceController {

    private final PushDeviceService service;

    @PutMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Enregistre (ou rafraîchit) le jeton FCM du téléphone pour l'utilisateur connecté",
            description = "Idempotent. Un jeton déjà rattaché à un autre utilisateur lui est retiré.")
    public ResponseEntity<Void> register(@Valid @RequestBody PushDeviceRequest request) {
        service.register(request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retire le jeton FCM du téléphone (déconnexion)")
    public ResponseEntity<Void> unregister(@Valid @RequestBody PushDeviceUnregisterRequest request) {
        service.unregister(request.token());
        return ResponseEntity.noContent().build();
    }
}
