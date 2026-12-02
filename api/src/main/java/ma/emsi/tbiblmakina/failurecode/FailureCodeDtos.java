package ma.emsi.tbiblmakina.failurecode;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;

/** DTO des codes de panne (EF-18). */
public final class FailureCodeDtos {

    private FailureCodeDtos() {
    }

    /** Création (id facultatif) ou mise à jour (version obligatoire ; le type n'est pas modifiable). */
    public record FailureCodeRequest(
            UUID id,
            @NotNull FailureCodeType type,
            @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String code,
            @NotBlank @Size(max = 200) String labelFr,
            @Size(max = 200) String labelAr,
            EquipmentFamily equipmentFamily,
            Long version) {
    }

    public record FailureCodeResponse(
            UUID id,
            FailureCodeType type,
            String code,
            String labelFr,
            String labelAr,
            EquipmentFamily equipmentFamily,
            Instant updatedAt,
            Long version) {

        public static FailureCodeResponse from(FailureCode f) {
            return new FailureCodeResponse(f.getId(), f.getType(), f.getCode(), f.getLabelFr(), f.getLabelAr(),
                    f.getEquipmentFamily(), f.getUpdatedAt(), f.getVersion());
        }
    }
}
