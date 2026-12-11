package ma.emsi.tbiblmakina.sync;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import org.springframework.http.HttpStatus;

/**
 * Curseur du flux {@code GET /api/sync/changes} (ENF-04, ADR 0015). Classe pure.
 *
 * <p>Chaque ligne synchronisée porte {@code changed_at} = heure de début de la transaction qui l'a écrite
 * (trigger V16). Le curseur rendu au mobile est le <b>début de la plus ancienne transaction encore ouverte</b>
 * (ou l'instant présent s'il n'y en a pas) : une transaction lancée avant la lecture et validée après a un
 * {@code changed_at} supérieur ou égal à ce curseur, elle sera donc lue au téléchargement suivant. Une ligne peut
 * être relue deux fois ; le mobile applique les changements de façon idempotente.
 *
 * <p>Format opaque pour le client : {@code v1.<microsecondes depuis l'epoch>}.
 */
public record ChangeCursor(Instant at) {

    private static final String PREFIX = "v1.";

    public ChangeCursor {
        at = at.truncatedTo(ChronoUnit.MICROS);
    }

    /** Curseur sûr : début de la plus ancienne transaction ouverte, jamais après l'instant présent. */
    public static ChangeCursor next(Instant oldestOpenTransactionStart, Instant now) {
        Instant at = oldestOpenTransactionStart == null || oldestOpenTransactionStart.isAfter(now)
                ? now : oldestOpenTransactionStart;
        return new ChangeCursor(at);
    }

    public String encode() {
        long micros = ChronoUnit.MICROS.between(Instant.EPOCH, at);
        return PREFIX + micros;
    }

    /**
     * Lit un curseur reçu du client.
     *
     * @throws ApiException 400 {@code SYNC_CURSOR_INVALID} si le format est inconnu
     */
    public static ChangeCursor decode(String value) {
        if (value == null || !value.startsWith(PREFIX)) {
            throw invalid();
        }
        try {
            long micros = Long.parseLong(value.substring(PREFIX.length()));
            return new ChangeCursor(Instant.EPOCH.plus(micros, ChronoUnit.MICROS));
        } catch (NumberFormatException | ArithmeticException e) {
            throw invalid();
        }
    }

    /**
     * Refuse un curseur plus ancien que la rétention des traces de suppression : le mobile doit alors tout
     * retélécharger (410 {@code SYNC_CURSOR_EXPIRED}), sinon il manquerait des retraits déjà purgés.
     */
    public ChangeCursor requireNotExpired(Instant now, Duration retention) {
        if (at.isBefore(now.minus(retention))) {
            throw new ApiException(HttpStatus.GONE, ErrorCodes.SYNC_CURSOR_EXPIRED,
                    "The synchronisation cursor is older than " + retention.toDays() + " days: download everything again");
        }
        return this;
    }

    private static ApiException invalid() {
        return ApiException.badRequest(ErrorCodes.SYNC_CURSOR_INVALID, "Unknown synchronisation cursor");
    }
}
