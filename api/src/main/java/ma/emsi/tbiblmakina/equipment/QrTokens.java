package ma.emsi.tbiblmakina.equipment;

import java.security.SecureRandom;
import java.util.Base64;

/** Jetons de QR code : 128 bits aléatoires en Base64 URL (22 caractères, imprévisibles). */
public final class QrTokens {

    private static final SecureRandom RANDOM = new SecureRandom();

    private QrTokens() {
    }

    public static String generate() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
