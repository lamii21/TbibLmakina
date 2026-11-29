# ADR 0003 — Suppression logique et champs d'audit

- **Statut** : Acceptée
- **Date** : 2026-11-29

## Contexte

L'historique complet d'un équipement (EF-05) et l'exactitude des indicateurs
MTBF/MTTR (EF-50) interdisent de perdre des données. La synchronisation
incrémentale (ENF-04) doit aussi propager les suppressions vers les mobiles, et la
résolution de conflits s'appuie sur un numéro de version (ENF-02).

## Décision

Chaque table métier porte :

| Colonne      | Type          | Rôle                                                      |
|--------------|---------------|-----------------------------------------------------------|
| `id`         | `uuid`        | UUID v7 (ADR 0002)                                         |
| `created_at` | `timestamptz` | Horodatage serveur de création                             |
| `updated_at` | `timestamptz` | Horodatage serveur de dernière modification (synchro delta) |
| `version`    | `bigint`      | Verrouillage optimiste JPA (`@Version`), conflits de synchro |
| `deleted_at` | `timestamptz` | `NULL` = actif ; renseigné = supprimé logiquement           |

Aucune suppression physique (`DELETE`) n'est faite par l'application.

## Conséquences

- Les requêtes de lecture filtrent `deleted_at IS NULL` (via `@SQLRestriction` Hibernate).
- La synchro envoie au mobile les lignes `updated_at > dernière_synchro`, suppressions comprises.
- Les index uniques métier doivent être partiels (`WHERE deleted_at IS NULL`).
- Une purge éventuelle (loi 09-08, données personnelles) fera l'objet d'une procédure dédiée.
