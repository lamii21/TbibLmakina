package ma.emsi.tbiblmakina.stock;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Cycle de vie d'une demande d'achat (EF-32) : DRAFT → SENT → RECEIVED, ou CANCELLED avant réception. */
public enum PurchaseRequestStatus {
    DRAFT, SENT, RECEIVED, CANCELLED;

    private static final Map<PurchaseRequestStatus, Set<PurchaseRequestStatus>> NEXT = Map.of(
            DRAFT, EnumSet.of(SENT, CANCELLED),
            SENT, EnumSet.of(RECEIVED, CANCELLED),
            RECEIVED, EnumSet.noneOf(PurchaseRequestStatus.class),
            CANCELLED, EnumSet.noneOf(PurchaseRequestStatus.class));

    public boolean canMoveTo(PurchaseRequestStatus to) {
        return NEXT.get(this).contains(to);
    }

    /** Ouverte : compte pour la règle « une seule demande ouverte par pièce ». */
    public boolean isOpen() {
        return this == DRAFT || this == SENT;
    }
}
