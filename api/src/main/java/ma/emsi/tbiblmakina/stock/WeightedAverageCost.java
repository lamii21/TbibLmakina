package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Prix moyen pondéré (PMP, EF-34) : à chaque entrée, (Q × PMP + q × c) ÷ (Q + q), où Q est le stock
 * physique avant l'entrée. Sans stock (Q ≤ 0), le PMP devient le coût de l'entrée. Calculé sur
 * 4 décimales pour que les arrondis ne s'accumulent pas.
 */
public final class WeightedAverageCost {

    public static final int SCALE = 4;

    private WeightedAverageCost() {
    }

    public static BigDecimal afterEntry(BigDecimal onHand, BigDecimal averageCost, BigDecimal quantity,
            BigDecimal unitCost) {
        if (quantity.signum() <= 0) {
            throw new IllegalArgumentException("An entry has a positive quantity");
        }
        if (onHand.signum() <= 0) {
            return unitCost.setScale(SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal value = onHand.multiply(averageCost).add(quantity.multiply(unitCost));
        return value.divide(onHand.add(quantity), SCALE, RoundingMode.HALF_UP);
    }
}
