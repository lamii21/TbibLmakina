package ma.emsi.tbiblmakina.stock;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Lien pièce ↔ équipement compatible (table de liaison sans champs communs, EF-30). */
@Entity
@Table(name = "equipment_parts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EquipmentPart {

    @EmbeddedId
    private Key id;

    public EquipmentPart(UUID equipmentId, UUID partId) {
        this.id = new Key(equipmentId, partId);
    }

    @Embeddable
    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    public static class Key implements Serializable {

        @jakarta.persistence.Column(name = "equipment_id")
        private UUID equipmentId;

        @jakarta.persistence.Column(name = "part_id")
        private UUID partId;

        public Key(UUID equipmentId, UUID partId) {
            this.equipmentId = equipmentId;
            this.partId = partId;
        }
    }
}
