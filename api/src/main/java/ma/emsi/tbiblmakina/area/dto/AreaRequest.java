package ma.emsi.tbiblmakina.area.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;
import ma.emsi.tbiblmakina.area.AreaType;

public record AreaRequest(
        UUID id,
        @NotNull UUID siteId,
        /** Atelier parent (uniquement pour une ligne). */
        UUID parentId,
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 150) String name,
        @NotNull AreaType type,
        @DecimalMin("0") BigDecimal productionValuePerHour,
        Long version) {
}
