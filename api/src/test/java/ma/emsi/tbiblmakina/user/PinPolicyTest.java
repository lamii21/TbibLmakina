package ma.emsi.tbiblmakina.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ma.emsi.tbiblmakina.common.error.ApiException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** ADR 0008 : PIN opérateur à 4 chiffres, combinaisons triviales refusées. */
class PinPolicyTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "0000", "1111", "9999",          // chiffres identiques
            "0123", "1234", "6789",          // suites croissantes
            "9876", "4321", "3210",          // suites décroissantes
            "1212", "6969", "1010",          // abab
            "1122", "7788",                  // aabb
            "2580", "0852", "1470", "3690",  // colonnes du pavé
            "1004", "2000",                  // PIN fréquents
            "", "123", "12345", "12a4", " 4739"})
    void rejectsTrivialOrMalformedPins(String pin) {
        assertThat(PinPolicy.isAcceptable(pin)).isFalse();
        assertThatThrownBy(() -> PinPolicy.check(pin))
                .isInstanceOf(ApiException.class)
                .hasFieldOrPropertyWithValue("code", "PIN_TOO_WEAK");
    }

    @ParameterizedTest
    @ValueSource(strings = {"4739", "8152", "3071", "5926", "0482"})
    void acceptsNonTrivialPins(String pin) {
        assertThat(PinPolicy.isAcceptable(pin)).isTrue();
    }

    @org.junit.jupiter.api.Test
    void rejectsNull() {
        assertThat(PinPolicy.isAcceptable(null)).isFalse();
    }
}
