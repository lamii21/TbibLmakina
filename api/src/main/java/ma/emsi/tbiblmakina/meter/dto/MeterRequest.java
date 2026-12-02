package ma.emsi.tbiblmakina.meter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import ma.emsi.tbiblmakina.meter.MeterKind;

/** Création (id facultatif) ou mise à jour (version obligatoire) d'un compteur. */
public record MeterRequest(
        UUID id,
        @NotBlank @Size(max = 100) String name,
        @NotNull MeterKind kind,
        @NotBlank @Size(max = 16) String unit,
        Long version) {
}
