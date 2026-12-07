package ma.emsi.tbiblmakina.stock;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** Mouvement de stock, en ajout seul : le stock est toujours la somme des mouvements (§7.1, ADR 0013). */
@Entity
@Table(name = "stock_movements")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockMovement extends BaseEntity {

    @Column(name = "part_id", nullable = false, updatable = false)
    private UUID partId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private MovementType type;

    /** Positive, sauf pour un ajustement (écart signé). */
    @Column(nullable = false, precision = 12, scale = 3, updatable = false)
    private BigDecimal quantity;

    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 4, updatable = false)
    private BigDecimal unitCost;

    @Column(name = "work_order_id", updatable = false)
    private UUID workOrderId;

    @Column(name = "purchase_request_id", updatable = false)
    private UUID purchaseRequestId;

    @Column(name = "performed_by", nullable = false, updatable = false)
    private UUID performedBy;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(columnDefinition = "text", updatable = false)
    private String reason;

    StockMovement(UUID partId, MovementType type, BigDecimal quantity, BigDecimal unitCost, UUID workOrderId,
            UUID purchaseRequestId, UUID performedBy, Instant occurredAt, String reason) {
        this.partId = partId;
        this.type = type;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.workOrderId = workOrderId;
        this.purchaseRequestId = purchaseRequestId;
        this.performedBy = performedBy;
        this.occurredAt = occurredAt;
        this.reason = reason;
    }

    /** Effet sur le stock physique : négatif pour une sortie. */
    public BigDecimal signedQuantity() {
        return type == MovementType.ISSUE ? quantity.negate() : quantity;
    }
}
