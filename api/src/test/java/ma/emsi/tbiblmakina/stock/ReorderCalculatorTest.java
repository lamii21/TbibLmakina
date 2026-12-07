package ma.emsi.tbiblmakina.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import ma.emsi.tbiblmakina.stock.ReorderCalculator.Input;
import ma.emsi.tbiblmakina.stock.ReorderCalculator.Result;
import org.junit.jupiter.api.Test;

/** EI-14 : point de commande = consommation moyenne × délai + stock de sécurité ; quantité suggérée. */
class ReorderCalculatorTest {

    private static Result compute(String consumed, int window, int lead, String safety, String available, int cycle) {
        return ReorderCalculator.compute(new Input(new BigDecimal(consumed), window, lead, new BigDecimal(safety),
                new BigDecimal(available), cycle));
    }

    @Test
    void appliesTheDocumentedFormula() {
        // 18 sorties nettes en 90 jours = 0,2 / jour ; délai 10 j ; sécurité 2 → point de commande 4.
        Result r = compute("18", 90, 10, "2", "3", 30);
        assertThat(r.averageDailyConsumption()).isEqualByComparingTo("0.2");
        assertThat(r.reorderPoint()).isEqualByComparingTo("4");
        // 4 + 0,2 × 30 − 3 = 7
        assertThat(r.suggestedQuantity()).isEqualByComparingTo("7");
        assertThat(r.belowReorderPoint()).isTrue();
    }

    @Test
    void roundsTheAverageThenTheReorderPointAndCeilsTheSuggestion() {
        Result r = compute("8", 90, 10, "1", "2", 30);
        assertThat(r.averageDailyConsumption()).isEqualByComparingTo("0.0889");
        assertThat(r.reorderPoint()).isEqualByComparingTo("1.89"); // 0,889 + 1
        assertThat(r.suggestedQuantity()).isEqualByComparingTo("3"); // ⌈1,89 + 2,667 − 2⌉ = ⌈2,557⌉
        assertThat(r.belowReorderPoint()).isFalse();
    }

    @Test
    void neverSuggestsANegativeQuantity() {
        Result r = compute("9", 90, 7, "1", "50", 30);
        assertThat(r.suggestedQuantity()).isEqualByComparingTo("0");
        assertThat(r.belowReorderPoint()).isFalse();
    }

    @Test
    void withoutConsumptionTheReorderPointIsTheSafetyStock() {
        Result r = compute("0", 90, 21, "2", "1", 30);
        assertThat(r.averageDailyConsumption()).isEqualByComparingTo("0");
        assertThat(r.reorderPoint()).isEqualByComparingTo("2");
        assertThat(r.suggestedQuantity()).isEqualByComparingTo("1");
    }

    @Test
    void moreReturnsThanIssuesCountAsNoConsumption() {
        assertThat(compute("-3", 90, 10, "1", "5", 30).averageDailyConsumption()).isEqualByComparingTo("0");
    }

    @Test
    void rejectsAnEmptyWindow() {
        assertThatThrownBy(() -> compute("1", 0, 10, "0", "0", 30)).isInstanceOf(IllegalArgumentException.class);
    }
}
