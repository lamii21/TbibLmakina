package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Quantité proposée par une demande d'achat automatique (EF-32, EI-14). */
@Component
@RequiredArgsConstructor
public class ReplenishmentAdvisor {

    private final ReorderPointService reorderPoints;

    /**
     * Quantité suggérée par le point de commande dynamique (EI-14) si la pièce a été consommée sur la
     * fenêtre ; sinon la quantité de réapprovisionnement de la pièce si elle est renseignée ; sinon de
     * quoi revenir au seuil minimum plus le stock de sécurité (au moins une unité).
     */
    public BigDecimal automaticOrderQuantity(Part part) {
        ReorderPointService.ReorderPointResponse reorder = reorderPoints.compute(part);
        if (reorder.averageDailyConsumption().signum() > 0 && reorder.suggestedQuantity().signum() > 0) {
            return reorder.suggestedQuantity();
        }
        if (part.getReorderQuantity() != null && part.getReorderQuantity().signum() > 0) {
            return part.getReorderQuantity();
        }
        return fallback(part);
    }

    static BigDecimal fallback(Part part) {
        BigDecimal gap = part.getMinStock().add(part.getSafetyStock()).subtract(part.getQuantityAvailable());
        return gap.max(BigDecimal.ONE).setScale(0, RoundingMode.CEILING);
    }
}
