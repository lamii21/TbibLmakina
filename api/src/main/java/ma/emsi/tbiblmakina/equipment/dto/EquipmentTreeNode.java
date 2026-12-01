package ma.emsi.tbiblmakina.equipment.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.equipment.EquipmentStatus;

/**
 * Nœud de l'arborescence (EF-01) : SITE > WORKSHOP > LINE > EQUIPMENT (> EQUIPMENT ...).
 * {@code status} et {@code criticality} ne sont renseignés que pour les équipements.
 */
public record EquipmentTreeNode(
        UUID id,
        NodeType type,
        String code,
        String name,
        EquipmentStatus status,
        Criticality criticality,
        List<EquipmentTreeNode> children) {

    public enum NodeType {
        SITE, WORKSHOP, LINE, EQUIPMENT
    }

    public static EquipmentTreeNode of(UUID id, NodeType type, String code, String name,
            EquipmentStatus status, Criticality criticality) {
        return new EquipmentTreeNode(id, type, code, name, status, criticality, new ArrayList<>());
    }
}
