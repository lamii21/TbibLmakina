package ma.emsi.tbiblmakina.site.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Création (id facultatif, généré côté client) ou mise à jour (version obligatoire,
 * contrôlée par le service) d'un site.
 */
public record SiteRequest(
        UUID id,
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 100) String city,
        @Size(max = 500) String address,
        Long version) {
}
