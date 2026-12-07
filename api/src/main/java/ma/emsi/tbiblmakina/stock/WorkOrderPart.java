package ma.emsi.tbiblmakina.stock;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/**
 * Pièce prévue sur un OT (EF-33) : quantité réservée, et sorties nettes en cache. Une ligne par
 * pièce et par OT ; modifiée seulement sous le verrou de la pièce ({@link StockLedger}).
 */
@Entity
@Table(name = "work_order_parts")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkOrderPart extends BaseEntity {

    @Column(name = "work_order_id", nullable = false, updatable = false)
    private UUID workOrderId;

    @Column(name = "part_id", nullable = false, updatable = false)
    private UUID partId;

    @Column(name = "quantity_reserved", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityReserved = BigDecimal.ZERO;

    @Column(name = "quantity_consumed", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityConsumed = BigDecimal.ZERO;

    WorkOrderPart(UUID workOrderId, UUID partId) {
        this.workOrderId = workOrderId;
        this.partId = partId;
    }

    void setQuantityReserved(BigDecimal quantityReserved) {
        this.quantityReserved = quantityReserved;
    }

    void setQuantityConsumed(BigDecimal quantityConsumed) {
        this.quantityConsumed = quantityConsumed;
    }
}
