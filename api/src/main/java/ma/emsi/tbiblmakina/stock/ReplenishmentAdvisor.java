package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/** Quantité proposée par une demande d'achat automatique (EF-32). */
@Component
public class ReplenishmentAdvisor {

    /**
     * Quantité de réapprovisionnement de la pièce si elle est renseignée, sinon de quoi revenir au
     * seuil minimum plus le stock de sécurité (au moins une unité), arrondie à l'unité supérieure.
     */
    public BigDecimal automaticOrderQuantity(Part part) {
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
