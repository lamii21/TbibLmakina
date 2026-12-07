package ma.emsi.tbiblmakina.telemetry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.meter.MeterKind;

/**
 * Tampon en mémoire des mesures de la minute en cours, par compteur (ADR 0012). Une minute close
 * donne un relevé : dernière valeur pour un COUNTER, moyenne et maximum pour une jauge. Classe pure
 * et synchronisée (fil MQTT et balayage périodique) : une seule instance de l'API.
 */
public class MinuteAggregator {

    /** Mesure appliquée à un compteur. */
    public record Sample(UUID meterId, MeterKind kind, BigDecimal value, Instant at) {
    }

    /** Relevé d'une minute close, à persister. */
    public record MinuteReading(UUID meterId, Instant minute, BigDecimal value, BigDecimal maxValue, Instant readAt,
            int samples) {
    }

    private static final class Bucket {
        final MeterKind kind;
        final Instant minute;
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal max;
        BigDecimal last;
        Instant lastAt;
        int count;

        Bucket(MeterKind kind, Instant minute) {
            this.kind = kind;
            this.minute = minute;
        }

        void add(BigDecimal value, Instant at) {
            sum = sum.add(value);
            max = max == null || value.compareTo(max) > 0 ? value : max;
            if (lastAt == null || !at.isBefore(lastAt)) {
                last = value;
                lastAt = at;
            }
            count++;
        }

        MinuteReading close(UUID meterId) {
            if (kind == MeterKind.COUNTER) {
                return new MinuteReading(meterId, minute, last, null, lastAt, count);
            }
            BigDecimal avg = sum.divide(BigDecimal.valueOf(count), 3, RoundingMode.HALF_UP);
            return new MinuteReading(meterId, minute, avg, max, lastAt, count);
        }
    }

    private final Map<UUID, Bucket> open = new HashMap<>();
    /** Dernière minute close par compteur : une mesure en retard sur une minute déjà persistée est ignorée. */
    private final Map<UUID, Instant> closedUpTo = new HashMap<>();

    /** Ajoute une mesure ; renvoie la minute précédente du compteur si celle-ci vient de se terminer. */
    public synchronized List<MinuteReading> add(Sample sample) {
        Instant minute = sample.at().truncatedTo(ChronoUnit.MINUTES);
        Instant closed = closedUpTo.get(sample.meterId());
        if (closed != null && !minute.isAfter(closed)) {
            return List.of();
        }
        List<MinuteReading> result = new ArrayList<>(1);
        Bucket bucket = open.get(sample.meterId());
        if (bucket != null && minute.isAfter(bucket.minute)) {
            result.add(close(sample.meterId(), bucket));
            bucket = null;
        }
        if (bucket == null) {
            bucket = new Bucket(sample.kind(), minute);
            open.put(sample.meterId(), bucket);
        } else if (minute.isBefore(bucket.minute)) {
            return result; // en retard sur la minute ouverte : déjà comptée dans la valeur courante
        }
        bucket.add(sample.value(), sample.at());
        return result;
    }

    /** Ferme les minutes terminées depuis au moins {@code grace} (compteur qui s'est tu). */
    public synchronized List<MinuteReading> sweep(Instant now, Duration grace) {
        List<MinuteReading> result = new ArrayList<>();
        Iterator<Map.Entry<UUID, Bucket>> it = open.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Bucket> entry = it.next();
            Instant end = entry.getValue().minute.plus(Duration.ofMinutes(1));
            if (!now.isBefore(end.plus(grace))) {
                it.remove();
                closedUpTo.put(entry.getKey(), entry.getValue().minute);
                result.add(entry.getValue().close(entry.getKey()));
            }
        }
        result.sort(Comparator.comparing(MinuteReading::minute));
        return result;
    }

    /** Ferme toutes les minutes ouvertes (arrêt de l'API). */
    public synchronized List<MinuteReading> drain() {
        return sweep(Instant.MAX.minus(Duration.ofDays(1)), Duration.ZERO);
    }

    public synchronized int openBuckets() {
        return open.size();
    }

    private MinuteReading close(UUID meterId, Bucket bucket) {
        open.remove(meterId);
        closedUpTo.put(meterId, bucket.minute);
        return bucket.close(meterId);
    }
}
