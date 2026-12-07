package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Le disponible d'une pièce a changé (mouvement, réservation, libération). Publié par
 * {@link StockLedger} dans la transaction métier, sous le verrou de la pièce : l'alerte de seuil
 * (EF-32) l'écoute de façon synchrone.
 */
public record StockLevelChanged(UUID partId, BigDecimal availableBefore, BigDecimal availableAfter) {
}
