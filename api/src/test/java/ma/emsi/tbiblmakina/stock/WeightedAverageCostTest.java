package ma.emsi.tbiblmakina.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** EF-34 : prix moyen pondéré recalculé à chaque entrée. */
class WeightedAverageCostTest {

    private static BigDecimal pmp(String onHand, String average, String qty, String cost) {
        return WeightedAverageCost.afterEntry(new BigDecimal(onHand), new BigDecimal(average), new BigDecimal(qty),
                new BigDecimal(cost));
    }

    @Test
    void firstEntryTakesItsOwnCost() {
        assertThat(pmp("0", "0", "10", "100")).isEqualByComparingTo("100");
    }

    @Test
    void entriesAreWeightedByQuantity() {
        assertThat(pmp("10", "100", "10", "130")).isEqualByComparingTo("115");
        assertThat(pmp("17", "115", "5", "200")).isEqualByComparingTo("134.3182");
    }

    @Test
    void anEmptyStockForgetsTheOldAverage() {
        assertThat(pmp("0", "500", "2", "80")).isEqualByComparingTo("80");
    }

    @Test
    void keepsFourDecimals() {
        assertThat(pmp("3", "10", "1", "11").scale()).isEqualTo(4);
        assertThat(pmp("3", "10", "1", "11")).isEqualByComparingTo("10.25");
    }

    @Test
    void refusesANonPositiveEntry() {
        assertThatThrownBy(() -> pmp("1", "1", "0", "1")).isInstanceOf(IllegalArgumentException.class);
    }
}
