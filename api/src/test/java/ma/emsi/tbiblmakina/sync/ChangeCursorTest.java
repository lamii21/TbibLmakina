package ma.emsi.tbiblmakina.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import ma.emsi.tbiblmakina.common.error.ApiException;
import org.junit.jupiter.api.Test;

class ChangeCursorTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00.123456789Z");

    @Test
    void cursorIsTheStartOfTheOldestOpenTransaction() {
        Instant longTransaction = NOW.minusSeconds(40);
        assertThat(ChangeCursor.next(longTransaction, NOW).at()).isEqualTo(Instant.parse("2026-12-11T09:59:20.123456Z"));
    }

    @Test
    void withoutOpenTransactionOrWithAClockAhead_cursorIsNow() {
        assertThat(ChangeCursor.next(null, NOW).at()).isEqualTo(Instant.parse("2026-12-11T10:00:00.123456Z"));
        assertThat(ChangeCursor.next(NOW.plusSeconds(1), NOW).at()).isEqualTo(Instant.parse("2026-12-11T10:00:00.123456Z"));
    }

    @Test
    void encodeDecodeKeepsMicroseconds() {
        ChangeCursor cursor = ChangeCursor.next(null, NOW);
        assertThat(cursor.encode()).isEqualTo("v1.1796983200123456");
        assertThat(ChangeCursor.decode(cursor.encode())).isEqualTo(cursor);
    }

    @Test
    void unknownFormatIsRejected() {
        for (String bad : new String[] {null, "", "2026-12-11T10:00:00Z", "v1.abc", "v2.12"}) {
            assertThatThrownBy(() -> ChangeCursor.decode(bad)).isInstanceOf(ApiException.class)
                    .hasFieldOrPropertyWithValue("code", "SYNC_CURSOR_INVALID");
        }
    }

    @Test
    void cursorOlderThanTheTombstoneRetentionIsGone() {
        Duration retention = Duration.ofDays(30);
        ChangeCursor recent = new ChangeCursor(NOW.minus(Duration.ofDays(29)));
        assertThat(recent.requireNotExpired(NOW, retention)).isEqualTo(recent);
        assertThatThrownBy(() -> new ChangeCursor(NOW.minus(Duration.ofDays(31))).requireNotExpired(NOW, retention))
                .isInstanceOf(ApiException.class)
                .hasFieldOrPropertyWithValue("code", "SYNC_CURSOR_EXPIRED");
    }
}
