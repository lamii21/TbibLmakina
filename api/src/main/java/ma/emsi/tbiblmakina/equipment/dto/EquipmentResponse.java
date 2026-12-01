package ma.emsi.tbiblmakina.equipment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import ma.emsi.tbiblmakina.equipment.EquipmentStatus;

/**
 * Fiche équipement. {@code qrToken} est exposé volontairement : l'app mobile le reçoit dans
 * les données synchronisées pour retrouver un équipement par scan, même hors ligne.
 */
public record EquipmentResponse(
        UUID id,
        String code,
        String name,
        EquipmentFamily family,
        String brand,
        String model,
        String serialNumber,
        LocalDate commissioningDate,
        Criticality criticality,
        EquipmentStatus status,
        BigDecimal productionValuePerHour,
        LocalDate warrantyEndDate,
        Ref site,
        Ref workshop,
        Ref area,
        Ref parent,
        Ref supplier,
        String qrToken,
        String qrUrl,
        Instant createdAt,
        Instant updatedAt,
        Long version) {

    public record Ref(UUID id, String code, String name) {
    }

    public static EquipmentResponse from(Equipment e, String qrUrl) {
        Area area = e.getArea();
        Ref site = new Ref(area.getSite().getId(), area.getSite().getCode(), area.getSite().getName());
        // Une ligne est rangée sous son atelier ; une zone sans parent est elle-même l'atelier.
        Area workshopArea = area.getParent() != null ? area.getParent() : area;
        Ref workshop = new Ref(workshopArea.getId(), workshopArea.getCode(), workshopArea.getName());
        Ref areaRef = new Ref(area.getId(), area.getCode(), area.getName());
        Ref parent = e.getParent() == null ? null
                : new Ref(e.getParent().getId(), e.getParent().getCode(), e.getParent().getName());
        Ref supplier = e.getSupplier() == null ? null
                : new Ref(e.getSupplier().getId(), null, e.getSupplier().getName());
        return new EquipmentResponse(e.getId(), e.getCode(), e.getName(), e.getFamily(), e.getBrand(), e.getModel(),
                e.getSerialNumber(), e.getCommissioningDate(), e.getCriticality(), e.getStatus(),
                e.getProductionValuePerHour(), e.getWarrantyEndDate(), site, workshop, areaRef, parent, supplier,
                e.getQrToken(), qrUrl, e.getCreatedAt(), e.getUpdatedAt(), e.getVersion());
    }
}
