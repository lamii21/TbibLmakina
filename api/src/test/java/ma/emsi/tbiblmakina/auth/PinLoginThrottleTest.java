package ma.emsi.tbiblmakina.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.security.PinProperties;
import ma.emsi.tbiblmakina.security.SecurityProperties;
import org.junit.jupiter.api.Test;

/** ADR 0008 : limitation par IP sur fenêtre glissante et verrouillage des matricules inconnus. */
class PinLoginThrottleTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-02T08:00:00Z"));
    private final PinLoginThrottle throttle = new PinLoginThrottle(
            new PinProperties(Duration.ofDays(30), 20, Duration.ofMinutes(10)),
            new SecurityProperties(
                    new SecurityProperties.Jwt("test-secret-0123456789abcdef-0123456789", "t", Duration.ofMinutes(15)),
                    new SecurityProperties.Refresh(Duration.ofDays(7), Duration.ofDays(30), "c", "/", false),
                    new SecurityProperties.Lockout(5, Duration.ofMinutes(15)),
                    List.of()),
            clock);

    @Test
    void twentyFailuresBlockTheAddressUntilTheOldestLeavesTheWindow() {
        for (int i = 0; i < 20; i++) {
            throttle.checkIp("10.0.0.1");
            throttle.recordIpFailure("10.0.0.1");
            clock.advance(Duration.ofSeconds(10));
        }
        assertThatThrownBy(() -> throttle.checkIp("10.0.0.1"))
                .isInstanceOf(ApiException.class)
                .hasFieldOrPropertyWithValue("code", "TOO_MANY_ATTEMPTS")
                .satisfies(e -> assertThat(((ApiException) e).getProperties().get("retryAfterSeconds"))
                        .isEqualTo(400L));
        assertThatCode(() -> throttle.checkIp("10.0.0.2")).doesNotThrowAnyException();

        // Le premier échec (t0) sort de la fenêtre de 10 min à t0 + 10 min.
        clock.set(Instant.parse("2026-12-02T08:10:00Z"));
        assertThatCode(() -> throttle.checkIp("10.0.0.1")).doesNotThrowAnyException();
    }

    @Test
    void unknownEmployeeNumberLocksAfterFiveFailuresForFifteenMinutes() {
        for (int i = 0; i < 4; i++) {
            throttle.registerPhantomFailure("GHOST-1");
        }
        assertThat(throttle.phantomLockedUntil("ghost-1")).isEmpty();

        throttle.registerPhantomFailure("ghost-1");
        assertThat(throttle.phantomLockedUntil("GHOST-1")).contains(clock.instant().plus(Duration.ofMinutes(15)));

        clock.advance(Duration.ofMinutes(15));
        assertThat(throttle.phantomLockedUntil("GHOST-1")).isEmpty();
    }

    static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        void set(Instant instant) {
            now = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
