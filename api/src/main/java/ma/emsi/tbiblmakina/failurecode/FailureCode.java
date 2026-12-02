package ma.emsi.tbiblmakina.failurecode;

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
 * Codification des pannes (EF-18) : listes paramétrables symptôme / cause / remède, éventuellement
 * propres à une famille d'équipements. Terminologie NF EN 13306.
 */
@Entity
@Table(name = "failure_codes")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FailureCode extends BaseEntity {

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private FailureCodeType type;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(name = "label_fr", nullable = false, length = 200)
    private String labelFr;

    @Column(name = "label_ar", length = 200)
    private String labelAr;

    /** null = applicable à toutes les familles. */
    @Enumerated(EnumType.STRING)
    @Column(name = "equipment_family", length = 32)
    private EquipmentFamily equipmentFamily;

    public FailureCode(FailureCodeType type, String code, String labelFr) {
        this.type = type;
        this.code = code;
        this.labelFr = labelFr;
    }
}
