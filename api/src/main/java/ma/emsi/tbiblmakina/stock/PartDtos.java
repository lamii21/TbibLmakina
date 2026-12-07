package ma.emsi.tbiblmakina.stock;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.Criticality;

/** DTO du catalogue de pièces (EF-30). */
public final class PartDtos {

    private PartDtos() {
    }

    /**
     * Création (id UUID v7 facultatif) ou mise à jour complète (version obligatoire). Les quantités
     * et le PMP n'en font pas partie : ils viennent des mouvements.
     */
    public record PartRequest(
            UUID id,
            @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9_./ -]+$") String reference,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 4000) String description,
            @NotNull PartCategory category,
            @NotBlank @Size(max = 16) String unit,
            @Size(max = 64) String warehouse,
            @Size(max = 16) String aisle,
            @Size(max = 16) String bin,
            @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal minStock,
            @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal safetyStock,
            @DecimalMin(value = "0", inclusive = false) @Digits(integer = 9, fraction = 3) BigDecimal reorderQuantity,
            @NotNull Criticality criticality,
            UUID preferredSupplierId,
            Long version) {
    }

    public record Ref(UUID id, String name) {
    }

    /** Demande d'achat ouverte (brouillon ou envoyée) de la pièce, s'il y en a une. */
    public record OpenPurchaseRequestRef(UUID id, String number, String status) {
    }

    public record PartResponse(
            UUID id,
            String reference,
            String name,
            String description,
            PartCategory category,
            String unit,
            String warehouse,
            String aisle,
            String bin,
            /** PMP en MAD (4 décimales). */
            BigDecimal averageUnitCost,
            BigDecimal minStock,
            BigDecimal safetyStock,
            BigDecimal reorderQuantity,
            BigDecimal quantityOnHand,
            BigDecimal quantityReserved,
            BigDecimal quantityAvailable,
            boolean belowMinimum,
            /** Valeur du stock physique au PMP, en MAD. */
            BigDecimal stockValue,
            String abcClass,
            Criticality criticality,
            Ref preferredSupplier,
            boolean hasPhoto,
            OpenPurchaseRequestRef openPurchaseRequest,
            Instant createdAt,
            Instant updatedAt,
            Long version) {
    }

    /** Fournisseur d'une pièce : référence chez lui, prix et délai propres à la pièce. */
    public record PartSupplierRequest(
            @Size(max = 64) String supplierReference,
            @DecimalMin("0") @Digits(integer = 10, fraction = 4) BigDecimal unitPrice,
            @Min(0) Integer leadTimeDays) {
    }

    public record PartSupplierResponse(
            UUID supplierId,
            String supplierName,
            String supplierReference,
            BigDecimal unitPrice,
            /** Délai propre à la pièce, sinon celui du fournisseur. */
            Integer leadTimeDays,
            boolean preferred) {
    }

    public record CompatibleEquipment(UUID id, String code, String name, String family) {
    }

    /** Réservation d'une pièce par un OT ouvert (choix de l'OT source d'un transfert d'urgence). */
    public record PartReservation(UUID workOrderId, String number, String status, String title, Instant plannedStart,
            String equipmentCode, String equipmentName, BigDecimal quantityReserved) {
    }

    /** Pièce compatible vue depuis la fiche équipement. */
    public record EquipmentPartResponse(UUID id, String reference, String name, PartCategory category, String unit,
            BigDecimal quantityAvailable, boolean belowMinimum) {
    }
}
