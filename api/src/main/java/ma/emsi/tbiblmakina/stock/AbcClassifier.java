package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Classement ABC (EF-34) sur la valeur consommée : les pièces sont triées par valeur décroissante ;
 * une pièce est en A tant que la part cumulée des pièces qui la précèdent est sous 80 %, en B sous
 * 95 %, en C au-delà. Une pièce sans consommation est en C. La première pièce consommée est donc
 * toujours en A, même si elle dépasse à elle seule 80 %.
 */
public final class AbcClassifier {

    public static final BigDecimal A_LIMIT = new BigDecimal("0.80");
    public static final BigDecimal B_LIMIT = new BigDecimal("0.95");

    private AbcClassifier() {
    }

    public record Item(UUID partId, BigDecimal value) {
    }

    public record Ranked(UUID partId, BigDecimal value, BigDecimal share, BigDecimal cumulativeShare, String abcClass) {
    }

    public static List<Ranked> classify(List<Item> items) {
        List<Item> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(Item::value).reversed().thenComparing(i -> i.partId().toString()));
        BigDecimal total = sorted.stream().map(Item::value).filter(v -> v.signum() > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Ranked> result = new ArrayList<>(sorted.size());
        BigDecimal cumulative = BigDecimal.ZERO;
        for (Item item : sorted) {
            if (total.signum() == 0 || item.value().signum() <= 0) {
                result.add(new Ranked(item.partId(), item.value(), BigDecimal.ZERO, cumulative, "C"));
                continue;
            }
            BigDecimal before = cumulative;
            BigDecimal share = item.value().divide(total, 6, RoundingMode.HALF_UP);
            cumulative = cumulative.add(share);
            String abc = before.compareTo(A_LIMIT) < 0 ? "A" : before.compareTo(B_LIMIT) < 0 ? "B" : "C";
            result.add(new Ranked(item.partId(), item.value(), share, cumulative.min(BigDecimal.ONE), abc));
        }
        return result;
    }
}
