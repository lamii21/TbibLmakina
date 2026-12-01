package ma.emsi.tbiblmakina.equipment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * Planche d'étiquettes QR (EF-04). {@code startPosition} (1 à 21, défaut 1) permet de
 * réutiliser une planche Avery L7160 déjà entamée, notamment pour une étiquette unique.
 */
public record LabelSheetRequest(
        @NotEmpty @Size(max = 200) List<UUID> ids,
        @Min(1) @Max(21) Integer startPosition) {
}
