package ma.emsi.tbiblmakina.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.meter.MeterKind;
import ma.emsi.tbiblmakina.telemetry.MinuteAggregator.MinuteReading;
import ma.emsi.tbiblmakina.telemetry.MinuteAggregator.Sample;
import org.junit.jupiter.api.Test;

/** Un relevé persisté par minute et par compteur (ADR 0012). */
class MinuteAggregatorTest {

    private static final Instant T0 = Instant.parse("2026-12-06T10:15:00Z");
    private static final Duration GRACE = Duration.ofSeconds(10);

    private final MinuteAggregator aggregator = new MinuteAggregator();
    private final UUID hours = UUID.randomUUID();
    private final UUID temperature = UUID.randomUUID();

    @Test
    void aCounterMinuteKeepsItsLastValueAndClosesOnTheFirstMessageOfTheNextMinute() {
        for (int i = 0; i < 12; i++) { // un message toutes les 5 s
            assertThat(aggregator.add(counter(new BigDecimal("1000.000").add(new BigDecimal("0.001").multiply(
                    BigDecimal.valueOf(i))), T0.plusSeconds(5L * i)))).isEmpty();
        }
        List<MinuteReading> closed = aggregator.add(counter(new BigDecimal("1000.012"), T0.plusSeconds(60)));

        assertThat(closed).singleElement().satisfies(r -> {
            assertThat(r.meterId()).isEqualTo(hours);
            assertThat(r.minute()).isEqualTo(T0);
            assertThat(r.value()).isEqualByComparingTo("1000.011");
            assertThat(r.maxValue()).isNull();
            assertThat(r.readAt()).isEqualTo(T0.plusSeconds(55));
            assertThat(r.samples()).isEqualTo(12);
        });
    }

    @Test
    void aGaugeMinuteGivesTheAverageAndTheMaximum() {
        aggregator.add(gauge("40", T0.plusSeconds(1)));
        aggregator.add(gauge("50", T0.plusSeconds(20)));
        aggregator.add(gauge("45.5", T0.plusSeconds(40)));
        List<MinuteReading> closed = aggregator.add(gauge("47", T0.plusSeconds(61)));

        assertThat(closed).singleElement().satisfies(r -> {
            assertThat(r.value()).isEqualByComparingTo("45.167"); // (40 + 50 + 45,5) / 3
            assertThat(r.maxValue()).isEqualByComparingTo("50");
            assertThat(r.readAt()).isEqualTo(T0.plusSeconds(40));
        });
    }

    @Test
    void eachMeterHasItsOwnMinute() {
        aggregator.add(counter(new BigDecimal("10"), T0.plusSeconds(5)));
        aggregator.add(gauge("40", T0.plusSeconds(5)));
        assertThat(aggregator.add(counter(new BigDecimal("11"), T0.plusSeconds(65)))).extracting(MinuteReading::meterId)
                .containsExactly(hours);
        assertThat(aggregator.openBuckets()).isEqualTo(2);
    }

    @Test
    void theSweepClosesTheMinuteOfASilentMachineAfterTheGracePeriod() {
        aggregator.add(gauge("40", T0.plusSeconds(30)));
        assertThat(aggregator.sweep(T0.plusSeconds(65), GRACE)).isEmpty();
        assertThat(aggregator.sweep(T0.plusSeconds(70), GRACE)).singleElement()
                .satisfies(r -> assertThat(r.value()).isEqualByComparingTo("40"));
        assertThat(aggregator.openBuckets()).isZero();
    }

    @Test
    void aLateSampleOfAnAlreadyClosedMinuteIsIgnored() {
        aggregator.add(gauge("40", T0.plusSeconds(30)));
        aggregator.add(gauge("42", T0.plusSeconds(62))); // ferme T0
        assertThat(aggregator.add(gauge("99", T0.plusSeconds(50)))).isEmpty();
        List<MinuteReading> next = aggregator.add(gauge("44", T0.plusSeconds(125)));
        assertThat(next).singleElement().satisfies(r -> {
            assertThat(r.minute()).isEqualTo(T0.plusSeconds(60));
            assertThat(r.maxValue()).isEqualByComparingTo("42");
        });
    }

    @Test
    void aGapOfSeveralMinutesClosesOnlyTheLastOpenMinute() {
        aggregator.add(counter(new BigDecimal("10"), T0));
        List<MinuteReading> closed = aggregator.add(counter(new BigDecimal("12"), T0.plus(Duration.ofMinutes(5))));
        assertThat(closed).singleElement().satisfies(r -> assertThat(r.minute()).isEqualTo(T0));
    }

    @Test
    void drainClosesEverything() {
        aggregator.add(counter(new BigDecimal("10"), T0));
        aggregator.add(gauge("40", T0));
        assertThat(aggregator.drain()).hasSize(2);
        assertThat(aggregator.openBuckets()).isZero();
    }

    @Test
    void volumeIsOneReadingPerMinuteAndPerMeter() {
        // 10 machines × 3 mesures, un message toutes les 5 s pendant une heure : 360 relevés, pas 21 600.
        List<UUID> meters = java.util.stream.IntStream.range(0, 30).mapToObj(i -> UUID.randomUUID()).toList();
        int persisted = 0;
        for (int s = 0; s < 3600; s += 5) {
            for (UUID m : meters) {
                persisted += aggregator.add(new Sample(m, MeterKind.GAUGE, BigDecimal.ONE, T0.plusSeconds(s))).size();
            }
        }
        persisted += aggregator.drain().size();
        assertThat(persisted).isEqualTo(30 * 60);
    }

    private Sample counter(BigDecimal value, Instant at) {
        return new Sample(hours, MeterKind.COUNTER, value, at);
    }

    private Sample gauge(String value, Instant at) {
        return new Sample(temperature, MeterKind.GAUGE, new BigDecimal(value), at);
    }
}
