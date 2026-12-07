package ma.emsi.tbiblmakina.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import ma.emsi.tbiblmakina.stock.AbcClassifier.Item;
import ma.emsi.tbiblmakina.stock.AbcClassifier.Ranked;
import org.junit.jupiter.api.Test;

/** EF-34 : classement ABC 80 % / 15 % / 5 % de la valeur consommée. */
class AbcClassifierTest {

    private static Item item(String value) {
        return new Item(UUID.randomUUID(), new BigDecimal(value));
    }

    private static Map<UUID, String> classes(List<Ranked> ranked) {
        return ranked.stream().collect(Collectors.toMap(Ranked::partId, Ranked::abcClass));
    }

    @Test
    void classicParetoSplit() {
        // Total 10 000 : 5 000 + 2 500 = 75 % → A ; la 3e commence à 75 % < 80 % → A aussi (cumul 85 %).
        Item a1 = item("5000");
        Item a2 = item("2500");
        Item a3 = item("1000");
        Item b1 = item("800");   // commence à 85 % → B
        Item b2 = item("300");   // commence à 93 % → B
        Item c1 = item("250");   // commence à 96 % → C
        Item c2 = item("150");   // commence à 98,5 % → C
        Item none = item("0");
        Map<UUID, String> result = classes(AbcClassifier.classify(List.of(c2, b1, none, a1, c1, a3, b2, a2)));
        assertThat(result.get(a1.partId())).isEqualTo("A");
        assertThat(result.get(a2.partId())).isEqualTo("A");
        assertThat(result.get(a3.partId())).isEqualTo("A");
        assertThat(result.get(b1.partId())).isEqualTo("B");
        assertThat(result.get(b2.partId())).isEqualTo("B");
        assertThat(result.get(c1.partId())).isEqualTo("C");
        assertThat(result.get(c2.partId())).isEqualTo("C");
        assertThat(result.get(none.partId())).isEqualTo("C");
    }

    @Test
    void rankedByDecreasingValueWithCumulativeShares() {
        List<Ranked> ranked = AbcClassifier.classify(List.of(item("100"), item("300"), item("600")));
        assertThat(ranked).extracting(Ranked::value).containsExactly(new BigDecimal("600"), new BigDecimal("300"),
                new BigDecimal("100"));
        assertThat(ranked.get(0).share()).isEqualByComparingTo("0.6");
        assertThat(ranked.get(1).cumulativeShare()).isEqualByComparingTo("0.9");
        assertThat(ranked.get(2).cumulativeShare()).isEqualByComparingTo("1");
        assertThat(ranked).extracting(Ranked::abcClass).containsExactly("A", "A", "B");
    }

    @Test
    void aSingleDominantPartIsStillA() {
        List<Ranked> ranked = AbcClassifier.classify(List.of(item("9000"), item("700"), item("300")));
        assertThat(ranked).extracting(Ranked::abcClass).containsExactly("A", "B", "C");
    }

    @Test
    void noConsumptionMeansEverythingInC() {
        List<Ranked> ranked = AbcClassifier.classify(List.of(item("0"), item("0")));
        assertThat(ranked).extracting(Ranked::abcClass).containsOnly("C");
        assertThat(AbcClassifier.classify(List.of())).isEmpty();
    }
}
