package ma.emsi.tbiblmakina.lockout;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import org.hibernate.annotations.SQLRestriction;

/**
 * Étape du modèle de check-list de consignation (EI-07, LOTO), paramétrable par l'administrateur.
 * Elle est copiée sur l'OT quand la consignation devient obligatoire (libellé figé).
 */
@Entity
@Table(name = "lockout_checklist_items")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LockoutChecklistItem extends BaseEntity {

    @Column(nullable = false)
    private int position;

    @Column(name = "label_fr", nullable = false, length = 300)
    private String labelFr;

    @Column(name = "label_ar", length = 300)
    private String labelAr;

    /** null = étape applicable à toutes les familles d'équipements. */
    @Enumerated(EnumType.STRING)
    @Column(name = "equipment_family", length = 32)
    private EquipmentFamily equipmentFamily;

    @Column(nullable = false)
    private boolean active = true;

    public LockoutChecklistItem(int position, String labelFr) {
        this.position = position;
        this.labelFr = labelFr;
    }
}
