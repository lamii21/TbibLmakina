package ma.emsi.tbiblmakina.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.security.PinProperties;
import ma.emsi.tbiblmakina.security.SecurityProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Protections de {@code POST /api/auth/pin-login} qui ne reposent pas sur la base (ADR 0008).
 *
 * <ul>
 *   <li><b>Limitation par IP</b> : au plus N échecs par adresse sur une fenêtre glissante, toutes
 *       cibles confondues. Le verrouillage par compte ne suffit pas : avec 10 000 PIN possibles,
 *       un attaquant essaierait un même PIN sur tous les matricules.</li>
 *   <li><b>Verrouillage « fantôme »</b> : un matricule inconnu (ou sans PIN) a lui aussi un
 *       compteur d'échecs et passe en 423 au 5e échec, comme un vrai compte. Le 423 ne révèle
 *       donc pas l'existence du matricule.</li>
 * </ul>
 *
 * <p>Limites assumées pour le PFA (ADR 0008) : compteurs en mémoire, perdus au redémarrage et
 * propres à une instance de l'API (pas de partage entre plusieurs instances).
 */
@Component
public class PinLoginThrottle {

    /** Au-delà, les entrées inactives sont purgées (borne mémoire face à un balayage). */
    static final int MAX_TRACKED_KEYS = 10_000;

    private final Map<String, Deque<Instant>> failuresByIp = new ConcurrentHashMap<>();
    private final Map<String, PhantomAccount> phantomAccounts = new ConcurrentHashMap<>();
    private final PinProperties pinProperties;
    private final SecurityProperties securityProperties;
    private final Clock clock;

    public PinLoginThrottle(PinProperties pinProperties, SecurityProperties securityProperties, Clock clock) {
        this.pinProperties = pinProperties;
        this.securityProperties = securityProperties;
        this.clock = clock;
    }

    /** 429 {@code TOO_MANY_ATTEMPTS} si l'adresse a épuisé ses essais ; aucun calcul de hash n'est fait. */
    public void checkIp(String ip) {
        Instant now = clock.instant();
        Deque<Instant> failures = failuresByIp.get(key(ip));
        if (failures == null) {
            return;
        }
        synchronized (failures) {
            prune(failures, now);
            if (failures.size() >= pinProperties.maxFailuresPerIp()) {
                Instant retryAt = failures.peekFirst().plus(pinProperties.ipWindow());
                long retryAfter = Math.max(1, Duration.between(now, retryAt).toSeconds());
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, ErrorCodes.TOO_MANY_ATTEMPTS,
                        "Too many failed attempts from this address, try again later",
                        Map.of("retryAfterSeconds", retryAfter));
            }
        }
    }

    public void recordIpFailure(String ip) {
        Instant now = clock.instant();
        evictIfTooLarge(now);
        Deque<Instant> failures = failuresByIp.computeIfAbsent(key(ip), k -> new ArrayDeque<>());
        synchronized (failures) {
            prune(failures, now);
            failures.addLast(now);
        }
    }

    /** Fin du verrouillage fantôme d'un matricule inconnu, s'il est en cours. */
    public Optional<Instant> phantomLockedUntil(String employeeNumber) {
        PhantomAccount account = phantomAccounts.get(key(employeeNumber));
        if (account == null) {
            return Optional.empty();
        }
        synchronized (account) {
            Instant now = clock.instant();
            return account.lockedUntil != null && account.lockedUntil.isAfter(now)
                    ? Optional.of(account.lockedUntil) : Optional.empty();
        }
    }

    /** Même règle que {@code User.registerFailedPin} : verrouillage après N échecs. */
    public void registerPhantomFailure(String employeeNumber) {
        Instant now = clock.instant();
        evictIfTooLarge(now);
        PhantomAccount account = phantomAccounts.computeIfAbsent(key(employeeNumber), k -> new PhantomAccount());
        synchronized (account) {
            account.lastSeen = now;
            account.failures++;
            if (account.failures >= securityProperties.lockout().maxAttempts()) {
                account.lockedUntil = now.plus(securityProperties.lockout().duration());
                account.failures = 0;
            }
        }
    }

    /** Pour les tests : remet les compteurs à zéro. */
    public void reset() {
        failuresByIp.clear();
        phantomAccounts.clear();
    }

    private void prune(Deque<Instant> failures, Instant now) {
        Instant threshold = now.minus(pinProperties.ipWindow());
        while (!failures.isEmpty() && !failures.peekFirst().isAfter(threshold)) {
            failures.pollFirst();
        }
    }

    private void evictIfTooLarge(Instant now) {
        if (failuresByIp.size() > MAX_TRACKED_KEYS) {
            failuresByIp.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    prune(e.getValue(), now);
                    return e.getValue().isEmpty();
                }
            });
        }
        if (phantomAccounts.size() > MAX_TRACKED_KEYS) {
            Instant staleBefore = now.minus(securityProperties.lockout().duration());
            phantomAccounts.values().removeIf(a -> {
                synchronized (a) {
                    return a.lastSeen.isBefore(staleBefore)
                            && (a.lockedUntil == null || !a.lockedUntil.isAfter(now));
                }
            });
        }
    }

    private static String key(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class PhantomAccount {
        private int failures;
        private Instant lockedUntil;
        private Instant lastSeen;
    }
}
