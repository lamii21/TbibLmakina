package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Point de commande dynamique (EI-14), classe pure.
 *
 * <pre>
 * consommation moyenne journalière = sorties nettes de la fenêtre ÷ nombre de jours de la fenêtre
 * point de commande                = consommation moyenne × délai fournisseur (j) + stock de sécurité
 * quantité suggérée                = ⌈max(0, point de commande + consommation moyenne × cycle (j) − disponible)⌉
 * </pre>
 *
 * La consommation moyenne est arrondie à 4 décimales et le point de commande à 2, avant d'être
 * réutilisés : la formule affichée avec ses valeurs redonne exactement le résultat.
 */
public final class ReorderCalculator {

    public static final String REORDER_POINT_FORMULA =
            "reorderPoint = averageDailyConsumption × leadTimeDays + safetyStock";
    public static final String SUGGESTED_QUANTITY_FORMULA =
            "suggestedQuantity = ceil(max(0, reorderPoint + averageDailyConsumption × orderCycleDays − quantityAvailable))";

    private ReorderCalculator() {
    }

    public record Input(BigDecimal consumedQuantity, int windowDays, int leadTimeDays, BigDecimal safetyStock,
            BigDecimal quantityAvailable, int orderCycleDays) {

        public Input {
            if (windowDays <= 0 || leadTimeDays < 0 || orderCycleDays < 0) {
                throw new IllegalArgumentException("Window must be positive, lead time and cycle not negative");
            }
        }
    }

    public record Result(BigDecimal averageDailyConsumption, BigDecimal reorderPoint, BigDecimal suggestedQuantity,
            boolean belowReorderPoint) {
    }

    public static Result compute(Input in) {
        // Des retours supérieurs aux sorties sur la fenêtre ne font pas une consommation négative.
        BigDecimal consumed = in.consumedQuantity().max(BigDecimal.ZERO);
        BigDecimal average = consumed.divide(BigDecimal.valueOf(in.windowDays()), 4, RoundingMode.HALF_UP);
        BigDecimal reorderPoint = average.multiply(BigDecimal.valueOf(in.leadTimeDays())).add(in.safetyStock())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal need = reorderPoint.add(average.multiply(BigDecimal.valueOf(in.orderCycleDays())))
                .subtract(in.quantityAvailable());
        BigDecimal suggested = need.max(BigDecimal.ZERO).setScale(0, RoundingMode.CEILING);
        return new Result(average, reorderPoint, suggested, in.quantityAvailable().compareTo(reorderPoint) < 0);
    }
}
