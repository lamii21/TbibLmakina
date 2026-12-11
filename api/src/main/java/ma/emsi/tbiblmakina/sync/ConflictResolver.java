package ma.emsi.tbiblmakina.sync;

import java.math.BigDecimal;
import java.util.Objects;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;

/**
 * Règles de résolution des conflits de synchronisation (cahier des charges §7.1, ADR 0015). Classe pure, sans
 * Spring ni base : les services l'appliquent quand une saisie du mobile hors ligne arrive avec sa base (la
 * valeur ou la version que le téléphone avait lue au moment de la saisie).
 *
 * <ul>
 *   <li>champs simples : fusion champ par champ à trois valeurs (base, mobile, serveur) ;</li>
 *   <li>statut : la transition la plus avancée gagne, <b>sauf</b> si le bureau est revenu en arrière depuis la
 *       base du mobile (réouverture) ou a annulé l'OT : décision du responsable ;</li>
 *   <li>pièces, photos, temps : ajout seul (traité par les services, pas ici) ;</li>
 *   <li>stock : recalculé à partir des mouvements (ADR 0013).</li>
 * </ul>
 */
public final class ConflictResolver {

    private ConflictResolver() {
    }

    /** Issue de la fusion d'un champ. */
    public enum FieldOutcome {
        /** Le mobile n'a pas modifié ce champ (mobile = base) : la valeur du serveur reste. */
        NOT_CHANGED_BY_MOBILE,
        /** Seul le mobile l'a modifié (serveur = base) : la valeur du mobile est appliquée. */
        APPLY,
        /** Les deux côtés ont écrit la même valeur (ou rejeu d'une saisie déjà appliquée) : rien à faire. */
        ALREADY_EQUAL,
        /** Les deux côtés l'ont modifié différemment : la valeur du serveur reste, le responsable tranche. */
        CONFLICT
    }

    /**
     * Fusion à trois valeurs d'un champ simple. Les nombres sont comparés par valeur ({@code 1.50 = 1.5}) et
     * une chaîne vide vaut null.
     */
    public static FieldOutcome mergeField(Object base, Object mobile, Object server) {
        Object b = normalize(base);
        Object m = normalize(mobile);
        Object s = normalize(server);
        if (same(m, s)) {
            return same(m, b) ? FieldOutcome.NOT_CHANGED_BY_MOBILE : FieldOutcome.ALREADY_EQUAL;
        }
        if (same(m, b)) {
            return FieldOutcome.NOT_CHANGED_BY_MOBILE;
        }
        if (same(s, b)) {
            return FieldOutcome.APPLY;
        }
        return FieldOutcome.CONFLICT;
    }

    /** Issue d'une transition envoyée par le mobile. */
    public enum StatusOutcome {
        /** L'OT est déjà au statut visé (rejeu, ou même décision au bureau). */
        ALREADY_THERE,
        /** Le serveur est déjà plus avancé, sans retour en arrière depuis la base : la transition est sans objet. */
        SUPERSEDED,
        /** La transition du mobile est appliquée (machine à états et conditions métier vérifiées ensuite). */
        APPLY,
        /**
         * Le bureau est revenu en arrière depuis la base du mobile (réouverture DONE → IN_PROGRESS) et le mobile
         * va plus loin : rien n'est appliqué automatiquement, le responsable tranche.
         */
        CONFLICT_ROLLBACK,
        /** Le bureau a annulé l'OT pendant que le technicien travaillait hors ligne : le responsable tranche. */
        CONFLICT_CANCELLED
    }

    /**
     * Décide du sort d'une transition du mobile vers {@code target}, l'OT étant à {@code server} côté serveur.
     *
     * @param rolledBackSinceBase vrai si une transition vers un statut moins avancé a été faite au serveur sur
     *                            une version au moins égale à la version de base du mobile
     */
    public static StatusOutcome resolveStatus(WorkOrderStatus server, WorkOrderStatus target,
            boolean rolledBackSinceBase) {
        Objects.requireNonNull(server);
        Objects.requireNonNull(target);
        if (server == target) {
            return StatusOutcome.ALREADY_THERE;
        }
        if (server == WorkOrderStatus.CANCELLED) {
            return StatusOutcome.CONFLICT_CANCELLED;
        }
        if (rolledBackSinceBase && WorkOrderStateMachine.isMoreAdvanced(target, server)) {
            // « La plus avancée gagne » suppose que le serveur a avancé depuis la base. Après un retour en arrière
            // décidé au bureau, une transition faite sur l'ancienne base n'écrase pas cette décision.
            return StatusOutcome.CONFLICT_ROLLBACK;
        }
        if (WorkOrderStateMachine.isMoreAdvanced(server, target)) {
            return StatusOutcome.SUPERSEDED;
        }
        return StatusOutcome.APPLY;
    }

    /** Vrai si la transition {@code from → to} recule dans le cycle de vie (réouverture). */
    public static boolean isRollback(WorkOrderStatus from, WorkOrderStatus to) {
        return from != null && WorkOrderStateMachine.isMoreAdvanced(from, to);
    }

    private static Object normalize(Object value) {
        if (value instanceof String s) {
            String trimmed = s.trim();
            return trimmed.isEmpty() ? null : trimmed;
        }
        if (value instanceof Number n && !(value instanceof BigDecimal)) {
            return new BigDecimal(n.toString());
        }
        return value;
    }

    private static boolean same(Object a, Object b) {
        if (a instanceof BigDecimal x && b instanceof BigDecimal y) {
            return x.compareTo(y) == 0;
        }
        return Objects.equals(a, b);
    }
}
