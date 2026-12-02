package ma.emsi.tbiblmakina.meter;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.error.ApiException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** EF-06 : un compteur cumulatif ne recule jamais ; une jauge peut monter ou descendre. */
class MeterReadingRuleTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));
    private static final Instant TWO_DAYS_AGO = NOW.minus(Duration.ofDays(2));

    private static MeterReading reading(String value, Instant readAt) {
        return new MeterReading(UUID.randomUUID(), new BigDecimal(value), readAt, ReadingSource.MANUAL, null);
    }

    @Nested
    class Counter {

        @Test
        void acceptsAValueHigherThanThePreviousReading() {
            assertThatCode(() -> MeterReadingRule.check(MeterKind.COUNTER, new BigDecimal("1250.5"), NOW, NOW,
                    reading("1200", YESTERDAY), null)).doesNotThrowAnyException();
        }

        @Test
        void acceptsAnEqualValue() {
            assertThatCode(() -> MeterReadingRule.check(MeterKind.COUNTER, new BigDecimal("1200.000"), NOW, NOW,
                    reading("1200", YESTERDAY), null)).doesNotThrowAnyException();
        }

        @Test
        void acceptsTheFirstReading() {
            assertThatCode(() -> MeterReadingRule.check(MeterKind.COUNTER, BigDecimal.ZERO, NOW, NOW, null, null))
                    .doesNotThrowAnyException();
        }

        @Test
        void rejectsAValueLowerThanThePreviousReading() {
            assertThatThrownBy(() -> MeterReadingRule.check(MeterKind.COUNTER, new BigDecimal("1199.999"), NOW, NOW,
                    reading("1200", YESTERDAY), null))
                    .isInstanceOf(ApiException.class)
                    .hasFieldOrPropertyWithValue("code", "METER_READING_DECREASING");
        }

        @Test
        void acceptsABackDatedReadingBetweenItsNeighbours() {
            assertThatCode(() -> MeterReadingRule.check(MeterKind.COUNTER, new BigDecimal("1100"), YESTERDAY, NOW,
                    reading("1000", TWO_DAYS_AGO), reading("1200", NOW))).doesNotThrowAnyException();
        }

        @Test
        void rejectsABackDatedReadingHigherThanTheFollowingOne() {
            assertThatThrownBy(() -> MeterReadingRule.check(MeterKind.COUNTER, new BigDecimal("1300"), YESTERDAY, NOW,
                    reading("1000", TWO_DAYS_AGO), reading("1200", NOW)))
                    .isInstanceOf(ApiException.class)
                    .hasFieldOrPropertyWithValue("code", "METER_READING_DECREASING");
        }
    }

    @Nested
    class Gauge {

        @Test
        void mayGoDown() {
            assertThatCode(() -> MeterReadingRule.check(MeterKind.GAUGE, new BigDecimal("41.5"), NOW, NOW,
                    reading("78", YESTERDAY), null)).doesNotThrowAnyException();
        }

        @Test
        void mayBeNegative() {
            assertThatCode(() -> MeterReadingRule.check(MeterKind.GAUGE, new BigDecimal("-18"), NOW, NOW,
                    reading("4", YESTERDAY), reading("5", NOW))).doesNotThrowAnyException();
        }
    }

    @Test
    void rejectsAReadingDatedInTheFuture() {
        Instant tomorrow = NOW.plus(Duration.ofDays(1));
        assertThatThrownBy(() -> MeterReadingRule.check(MeterKind.GAUGE, BigDecimal.ONE, tomorrow, NOW, null, null))
                .isInstanceOf(ApiException.class)
                .hasFieldOrPropertyWithValue("code", "METER_READING_IN_FUTURE");
    }

    @Test
    void toleratesAPhoneClockSlightlyAhead() {
        Instant soon = NOW.plus(Duration.ofMinutes(4));
        assertThatCode(() -> MeterReadingRule.check(MeterKind.COUNTER, BigDecimal.TEN, soon, NOW, null, null))
                .doesNotThrowAnyException();
    }
}
