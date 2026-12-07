package ma.emsi.tbiblmakina.stock;

/** Type de mouvement de stock (EF-31). La quantité est positive, sauf pour ADJUSTMENT (écart signé). */
public enum MovementType {
    /** Entrée (réception fournisseur, réapprovisionnement) : recalcule le PMP. */
    RECEIPT,
    /** Sortie, toujours liée à un OT (ADR 0004), valorisée au PMP du moment. */
    ISSUE,
    /** Retour d'une pièce non utilisée, lié à l'OT d'origine, valorisé au coût de ses sorties. */
    RETURN,
    /** Écart d'inventaire (magasinier, motif obligatoire), valorisé au PMP. */
    ADJUSTMENT
}
