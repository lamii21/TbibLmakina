package ma.emsi.tbiblmakina.stock;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.equipment.Criticality;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

/**
 * Pièce de rechange du catalogue (EF-30). Les quantités et le prix moyen pondéré (PMP) sont des
 * valeurs dérivées des mouvements : seul {@link StockLedger} les écrit, sous verrou de la pièce
 * (ADR 0013). Le client ne les envoie jamais.
 */
@Entity
@Table(name = "parts")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Part extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String reference;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PartCategory category;

    @Column(nullable = false, length = 16)
    private String unit;

    @Column(length = 64)
    private String warehouse;

    @Column(length = 16)
    private String aisle;

    @Column(length = 16)
    private String bin;

    @Column(name = "min_stock", nullable = false, precision = 12, scale = 3)
    private BigDecimal minStock = BigDecimal.ZERO;

    @Column(name = "safety_stock", nullable = false, precision = 12, scale = 3)
    private BigDecimal safetyStock = BigDecimal.ZERO;

    @Column(name = "reorder_quantity", precision = 12, scale = 3)
    private BigDecimal reorderQuantity;

    /** varchar(1) en base : sans JdbcTypeCode, Hibernate attendrait un char(1). */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 1)
    private Criticality criticality = Criticality.C;

    @Column(name = "preferred_supplier_id")
    private UUID preferredSupplierId;

    @Column(name = "photo_attachment_id")
    private UUID photoAttachmentId;

    /** Classe ABC (EF-34) : cache rafraîchi par {@link StockAnalyticsService}. */
    @Setter(AccessLevel.PACKAGE)
    @Column(name = "abc_class", length = 1)
    private String abcClass;

    /** PMP en MAD : recalculé à chaque entrée (et retour) par {@link StockLedger}. */
    @Setter(AccessLevel.NONE)
    @Column(name = "average_unit_cost", nullable = false, precision = 14, scale = 4)
    private BigDecimal averageUnitCost = BigDecimal.ZERO;

    /** Cache : somme des mouvements (jamais modifiable par le client). */
    @Setter(AccessLevel.NONE)
    @Column(name = "quantity_on_hand", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityOnHand = BigDecimal.ZERO;

    /** Cache : somme des réservations des OT ouverts. */
    @Setter(AccessLevel.NONE)
    @Column(name = "quantity_reserved", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityReserved = BigDecimal.ZERO;

    public Part(String reference, String name, PartCategory category, String unit) {
        this.reference = reference;
        this.name = name;
        this.category = category;
        this.unit = unit;
    }

    /** Disponible = physique − réservé (peut être négatif après un inventaire défavorable). */
    public BigDecimal getQuantityAvailable() {
        return quantityOnHand.subtract(quantityReserved);
    }

    public boolean isBelowMinimum() {
        return minStock.signum() > 0 && getQuantityAvailable().compareTo(minStock) < 0;
    }

    /** Écrit les valeurs dérivées recalculées par le grand livre (package : {@link StockLedger} seul). */
    void applyLedger(BigDecimal onHand, BigDecimal reserved, BigDecimal averageCost) {
        this.quantityOnHand = onHand;
        this.quantityReserved = reserved;
        this.averageUnitCost = averageCost;
    }
}
