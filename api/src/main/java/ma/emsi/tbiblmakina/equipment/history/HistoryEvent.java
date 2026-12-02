package ma.emsi.tbiblmakina.equipment.history;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Événement de la timeline d'un équipement (EF-05). {@code cost} est nul si l'utilisateur n'a
 * pas accès aux coûts (KPI_READ_ALL) ou si l'événement n'en porte pas.
 */
public record HistoryEvent(
        Type type,
        UUID id,
        Instant occurredAt,
        String reference,
        String title,
        String status,
        BigDecimal quantity,
        BigDecimal cost) {

    public enum Type {
        WORK_REQUEST, WORK_ORDER, PART_CONSUMPTION
    }
}
