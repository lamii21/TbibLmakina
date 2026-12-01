package ma.emsi.tbiblmakina.equipment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import ma.emsi.tbiblmakina.equipment.EquipmentStatus;

/**
 * Création (id UUID v7 facultatif, généré côté client) ou mise à jour complète (version
 * obligatoire) d'un équipement. Si {@code parentId} est renseigné, {@code areaId} doit être la
 * zone du parent. Le {@code qrToken} n'est jamais fourni par le client.
 */
public record EquipmentRequest(
        UUID id,
        @NotNull UUID areaId,
        UUID parentId,
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_.-]+$") String code,
        @NotBlank @Size(max = 200) String name,
        @NotNull EquipmentFamily family,
        @Size(max = 100) String brand,
        @Size(max = 100) String model,
        @Size(max = 100) String serialNumber,
        LocalDate commissioningDate,
        @NotNull Criticality criticality,
        @NotNull EquipmentStatus status,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal productionValuePerHour,
        UUID supplierId,
        LocalDate warrantyEndDate,
        Long version) {
}
