package ma.emsi.tbiblmakina.equipment.history;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Historique complet d'un équipement (EF-05) : timeline triée du plus récent au plus ancien. */
public record EquipmentHistoryResponse(
        UUID equipmentId,
        List<HistoryEvent> events,
        Totals totals) {

    /** Les montants (MAD) sont nuls sans accès aux coûts. */
    public record Totals(
            int workRequests,
            int workOrders,
            BigDecimal laborCost,
            BigDecimal partsCost,
            BigDecimal externalCost,
            BigDecimal totalCost) {
    }
}
