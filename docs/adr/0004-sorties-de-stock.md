# ADR 0004 — Droit de sortie de pièces : technicien et magasinier

- **Statut** : Acceptée
- **Date** : 2026-11-30

## Contexte

La matrice des droits du cahier des charges (§3.1), sur la ligne « Stock et pièces », donne :

- au technicien : « L + sortie » ;
- au magasinier : « C L M V ».

La sortie de pièces n'est mentionnée explicitement que pour le technicien. Pourtant, dans une PME, c'est souvent le magasinier qui remet physiquement la pièce au comptoir. Il saisit alors la sortie à la place du technicien, qui peut être sur le terrain ou hors ligne.

## Décision

La permission `STOCK_ISSUE` (enregistrer une sortie de pièce) est accordée :

- au **technicien**, depuis le terrain, y compris hors ligne via la file de synchronisation ;
- au **magasinier**, au comptoir du magasin.

Aucun autre rôle ne peut enregistrer une sortie. Une sortie est **toujours liée à un OT**, ce que garantit la contrainte `ck_stock_movements_out_work_order` de la migration V6. On sait donc toujours pour quelle intervention une pièce a été consommée, quel que soit l'auteur de la saisie.

## Conséquences

- `RolePermissions` : `STOCK_ISSUE` pour TECHNICIAN et STOREKEEPER. Le test `RolePermissionsTest.stockIssueIsGrantedToTechnicianAndStorekeeperOnly` fige ce choix.
- Le module Stock devra vérifier, pour un technicien, que l'OT de la sortie lui est bien affecté (règle « les siens »). Le magasinier peut, lui, saisir une sortie pour n'importe quel OT ouvert.
- `stock_movements.performed_by` indique qui a saisi la sortie ; le coût est imputé à l'OT dans les deux cas.
