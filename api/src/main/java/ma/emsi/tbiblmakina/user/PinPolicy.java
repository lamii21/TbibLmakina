package ma.emsi.tbiblmakina.user;

import java.util.Set;
import java.util.regex.Pattern;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import org.springframework.http.HttpStatus;

/**
 * Règles d'un PIN opérateur (ADR 0008) : exactement 4 chiffres, et pas un PIN trivial.
 * Avec 10 000 combinaisons seulement, les PIN les plus courants seraient trouvés en quelques
 * essais : ils sont refusés à la saisie par l'administrateur (et par le seeder de démo).
 *
 * <p>Refusés : 4 chiffres identiques (1111), suites croissantes ou décroissantes (1234, 9876),
 * motifs « abab » (1212) et « aabb » (1122), colonnes et diagonales du pavé numérique (2580, 1470,
 * 1590…) et quelques PIN très fréquents (1004, 2000…).
 */
public final class PinPolicy {

    private static final Pattern FOUR_DIGITS = Pattern.compile("^\\d{4}$");

    private static final Set<String> COMMON = Set.of(
            // Colonnes du pavé (téléphone 1-2-3 en haut) et leurs inverses.
            "2580", "0852", "1470", "0741", "3690", "0963", "1478", "8741", "3698", "8963",
            // Diagonales et coins.
            "1590", "0951", "3570", "0753", "1397", "7931", "1793", "3179",
            // PIN fréquents (études publiques sur les PIN à 4 chiffres).
            "1004", "2000", "2001", "1998", "1999", "2010", "4200", "6969", "1985", "1990");

    private PinPolicy() {
    }

    /** Vrai si le PIN respecte la politique. */
    public static boolean isAcceptable(String pin) {
        if (pin == null || !FOUR_DIGITS.matcher(pin).matches()) {
            return false;
        }
        int a = pin.charAt(0) - '0';
        int b = pin.charAt(1) - '0';
        int c = pin.charAt(2) - '0';
        int d = pin.charAt(3) - '0';
        boolean allSame = a == b && b == c && c == d;
        boolean ascending = b == a + 1 && c == b + 1 && d == c + 1;
        boolean descending = b == a - 1 && c == b - 1 && d == c - 1;
        boolean abab = a == c && b == d;
        boolean aabb = a == b && c == d;
        return !(allSame || ascending || descending || abab || aabb || COMMON.contains(pin));
    }

    /** Lève 400 {@code PIN_TOO_WEAK} si le PIN est refusé. */
    public static void check(String pin) {
        if (!isAcceptable(pin)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCodes.PIN_TOO_WEAK,
                    "The PIN must be 4 digits and must not be a trivial combination");
        }
    }
}
