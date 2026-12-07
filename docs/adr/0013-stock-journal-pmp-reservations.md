# ADR 0013 — Stock : journal des mouvements, PMP, réservations et historique de référence

- **Statut** : Acceptée
- **Date** : 2026-12-07
- **Exigences** : EF-30 à EF-34, EI-14, ENF-21, §7.1 (le stock est recalculé côté serveur)

## Contexte

Les tables du stock (`parts`, `stock_movements`, `purchase_requests`, `work_order_parts`) existent depuis V3/V5/V6, mais aucun code ne les alimentait. Leur vocabulaire (`IN`/`OUT`, statuts `SUBMITTED`/`APPROVED`/`ORDERED`, `unit_price`, `location`) ne correspondait plus au module à construire.

Le module doit répondre à plusieurs contraintes :

- le stock ne doit jamais devenir négatif, même si deux techniciens sortent la même pièce au même moment ;
- le coût des pièces doit être imputé à l'OT et à l'équipement, pour les indicateurs de la phase 8 ;
- une pièce réservée pour un OT planifié ne doit pas partir sur un autre OT ;
- le mobile hors ligne (phase 7) n'envoie jamais une quantité de stock (§7.1) ;
- les phases 8 (indicateurs) et 9 (IA) ont besoin d'un historique réaliste.

## Décision

### Le journal est la seule source de vérité

- Une quantité en stock n'est **jamais saisie** : elle est la somme signée des mouvements (`RECEIPT` +, `ISSUE` −, `RETURN` +, `ADJUSTMENT` signé). `parts.quantity_on_hand` et `parts.quantity_reserved` ne sont que des caches, recalculés par `StockLedger` dans la même transaction que le mouvement.
- Tout mouvement passe par `StockLedger`, sous **verrou pessimiste de la pièce** (`PartRepository.findByIdForUpdate`). Une sortie qui ferait passer le disponible sous zéro est refusée (409 `INSUFFICIENT_STOCK`, avec `quantityOnHand`, `quantityAvailable` et `reservedForWorkOrder`). Le test de concurrence (6 sorties simultanées pour un stock de 3) donne exactement 3 succès et 3 refus.
- Un mouvement porte un `id` client (UUID v7) : rejouer la même requête renvoie le mouvement existant (200), une requête différente avec le même `id` est refusée (409 `DATA_INTEGRITY_VIOLATION`). C'est ce que la file hors ligne de la phase 7 utilisera.
- Une sortie et un retour sont toujours liés à un OT (contrainte `ck_stock_movements_work_order`), un ajustement porte toujours son motif (`ck_stock_movements_reason`) et n'est permis qu'au magasinier (`STOCK_VALIDATE`).
- Droit de sortie : technicien sur **ses** OT et magasinier sur tout OT ouvert ([ADR 0004](0004-sorties-de-stock.md)). Un technicien qui vise l'OT d'un autre reçoit 404, comme partout ailleurs.

### Valorisation au prix moyen pondéré (PMP)

- À chaque entrée : `PMP = (Q × PMP + q × c) ÷ (Q + q)`, ou `c` si le stock était nul ou négatif. Le PMP est stocké avec 4 décimales (`numeric(14,4)`) pour que les arrondis ne s'accumulent pas ; il est affiché avec 2.
- Une sortie est valorisée au PMP du moment ; ce coût est figé dans `stock_movements.unit_cost` et alimente le coût des pièces de l'OT (`partsCost`) et de l'équipement (historique EF-05, KPI de la phase 8).
- Un retour est valorisé au coût moyen des sorties nettes de cet OT pour cette pièce (on rend ce qu'on a pris), et recalcule le PMP comme une entrée. Un ajustement est valorisé au PMP sans le modifier.
- Les coûts ne sont visibles qu'avec `KPI_READ_ALL` ou `KPI_READ_STOCK`.

### Réservations

- Une pièce se réserve sur un OT `NEW`, `PLANNED`, `IN_PROGRESS` ou `WAITING_PARTS`, par le responsable (droit de modifier l'OT), le magasinier, ou le technicien affecté. **Disponible = physique − réservé**.
- **Règle stricte** : une sortie est limitée au disponible plus la réservation de cet OT. Une réservation est consommée par la sortie et libérée à l'annulation ou à la clôture de l'OT (événement `WorkOrderStatusChanged`, publié par `WorkOrderService.transition`).
- **Urgence** : `POST /api/work-orders/{id}/parts/{partId}/reservation/transfer` (`fromWorkOrderId`, `quantity`, `reason`) déplace une réservation d'un OT à un autre. Elle est réservée au magasinier (`STOCK_VALIDATE`), le motif est obligatoire, l'opération est auditée et les responsables du site de l'OT qui perd sa réservation sont notifiés (`WORK_ORDER_RESERVATION_TRANSFERRED`).

### Seuil, demandes d'achat et point de commande

- Le seuil est franchi quand le disponible passe d'au moins `min_stock` à moins de `min_stock`. Le déclenchement se fait sur ce passage, pas sur l'état : une pièce déjà sous le seuil ne relance pas d'alerte à chaque sortie. Les magasiniers actifs reçoivent `STOCK_BELOW_MINIMUM` et une demande d'achat brouillon automatique est créée.
- **Une seule demande ouverte (`DRAFT` ou `SENT`) par pièce**, garantie par l'index unique partiel `uq_purchase_requests_open_part` : deux sorties concurrentes qui franchissent le seuil ne créent qu'une demande et une notification (test de concurrence).
- Cycle : `DRAFT → SENT` (fournisseur obligatoire) `→ RECEIVED` (crée l'entrée `RECEIPT` liée à la demande) ou `→ CANCELLED`.
- Quantité de la demande automatique : quantité suggérée par le point de commande dynamique (EI-14) si la pièce a été consommée dans les 90 derniers jours ; sinon `reorder_quantity` ; sinon de quoi revenir au seuil plus le stock de sécurité.
- **Point de commande (EI-14)** : `consommation moyenne journalière × délai fournisseur + stock de sécurité`. La consommation moyenne est calculée sur les sorties nettes des 90 derniers jours. Le délai est celui de la fiche pièce-fournisseur du fournisseur préféré, sinon du fournisseur, sinon `app.stock.default-lead-time-days` (14 j). La réponse indique la source du délai retenue. Quantité suggérée = `⌈max(0, point de commande + consommation moyenne × 30 j − disponible)⌉`. `GET /api/parts/{id}/reorder-point` renvoie la formule et ses valeurs.
- Classes ABC : 80 / 15 / 5 % de la valeur consommée sur 12 mois, recalculées chaque nuit (`app.stock.abc-cron`).

### Renommages de V13

Une migration (V13), sans perte de données, aligne le vocabulaire :

- types de mouvement `IN → RECEIPT` et `OUT → ISSUE` ;
- statuts de demande d'achat `SUBMITTED`, `APPROVED` et `ORDERED` regroupés en `SENT` ;
- colonne `parts.unit_price → average_unit_cost` ;
- `location` remplacée par `warehouse`, `aisle` et `bin` ;
- `critical` remplacée par `criticality` A/B/C.

`unit_cost` devient obligatoire sur chaque mouvement.

### Aucune nouvelle permission

La matrice §3.1 suffit : `STOCK_READ`, `STOCK_WRITE` (catalogue, entrées, brouillons), `STOCK_VALIDATE` (inventaire, envoi, réception et annulation d'une demande, transfert d'urgence), `STOCK_ISSUE` (sortie et retour), `KPI_READ_STOCK` (valorisation, ABC, coûts).

### Historique de référence de la démo

`DemoHistorySeeder` crée environ 50 OT clôturés sur 12 mois à partir d'une **graine fixe** (`DemoHistorySeeder.SEED`). Ces OT se répartissent ainsi :

- 31 correctifs issus d'une DI « machine à l'arrêt », avec un arrêt horodaté, des codes symptôme/cause/remède, des temps passés par technicien et des pièces cohérentes avec la panne ;
- 20 préventifs liés aux plans de la phase 4, sans arrêt.

Trois machines à problème (CAS-PRS-02, TNG-CNV-02, CAS-TRN-03) dominent le Pareto ; les deux premières voient leurs pannes se rapprocher avec le temps. `DemoStockSeeder` rejoue ensuite dans l'ordre chronologique les mouvements de stock correspondants, avec les règles ci-dessus.

**Ce seeder est l'historique de référence du projet.** En phase 9, le générateur de données de l'IA doit l'**étendre**, avec la même graine et les mêmes équipements. Il ne doit pas créer un historique concurrent : les indicateurs (phase 8), le Pareto et les modèles doivent raconter la même histoire.

## Conséquences

- Le mobile (phase 7) enverra des mouvements idempotents, jamais une quantité ; un conflit de stock se résout naturellement, puisque le serveur recalcule.
- Une sortie hors ligne peut être refusée au retour du réseau si le stock a été consommé entre-temps (409 `INSUFFICIENT_STOCK`). L'app devra le présenter comme un conflit à traiter, pas le perdre.
- Le verrou pessimiste sérialise les mouvements d'une même pièce. C'est acceptable pour le volume d'une PME, et c'est ce qui rend la règle « jamais négatif » vérifiable.
- `DemoDataIT` vérifie que le cache de chaque pièce de démo est égal à la somme de son journal.
