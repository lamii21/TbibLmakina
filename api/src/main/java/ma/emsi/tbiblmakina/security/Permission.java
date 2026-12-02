package ma.emsi.tbiblmakina.security;

/**
 * Permissions fines dérivées de la matrice des droits (cahier des charges §3.1).
 * Légende de la matrice : C = créer, L = lire, M = modifier, V = valider.
 *
 * <p>Les permissions *_OWN / *_ASSIGNED (« les siennes », « les siens ») ne suffisent pas
 * seules : le service du module doit en plus filtrer sur l'utilisateur courant.
 *
 * <p>Utilisation : {@code @PreAuthorize("hasAuthority('USER_MANAGE')")}.
 */
public enum Permission {
    // Équipements
    EQUIPMENT_READ,
    EQUIPMENT_WRITE,
    /** Saisie de relevés de compteur : écart assumé à la matrice §3.1, voir ADR 0005. */
    METER_READING_CREATE,

    // Demandes d'intervention (DI)
    WORK_REQUEST_CREATE,
    WORK_REQUEST_READ_ALL,
    WORK_REQUEST_READ_OWN,
    WORK_REQUEST_UPDATE,
    WORK_REQUEST_VALIDATE,

    // Ordres de travail (OT)
    WORK_ORDER_CREATE,
    WORK_ORDER_READ_ALL,
    WORK_ORDER_READ_ASSIGNED,
    WORK_ORDER_UPDATE_ALL,
    WORK_ORDER_UPDATE_ASSIGNED,
    WORK_ORDER_VALIDATE,

    // Plans préventifs
    PREVENTIVE_READ,
    PREVENTIVE_WRITE,

    // Stock et pièces
    STOCK_READ,
    STOCK_ISSUE,
    STOCK_WRITE,
    STOCK_VALIDATE,

    // Indicateurs et coûts
    KPI_READ_ALL,
    KPI_READ_OWN,
    KPI_READ_STOCK,

    // Utilisateurs et référentiels (sites, ateliers/lignes, codes de panne...)
    USER_MANAGE,
    REFERENTIAL_MANAGE
}
