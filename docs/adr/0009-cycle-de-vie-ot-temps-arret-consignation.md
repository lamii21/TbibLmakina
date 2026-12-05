# ADR 0009 — Cycle de vie des OT, temps d'arrêt et consignation

- **Statut** : Acceptée
- **Date** : 2026-12-04
- **Exigences** : EF-10 à EF-16, EI-07, §7.1 (synchronisation)

## Contexte

La phase 3 met en place le cycle complet d'une intervention, de la DI scannée par QR jusqu'à la clôture de l'OT. Trois points structurent le reste du projet :

1. les **statuts d'OT** : la synchronisation hors ligne (phase 7) doit résoudre les conflits par la règle « la transition la plus avancée gagne » (§7.1) ;
2. les **horodatages d'arrêt** : ils fondent le MTBF et la disponibilité (EF-16, phase 5) ;
3. la **consignation de sécurité** (LOTO, EI-07), règle bloquante sur les machines critiques.

## Décision

### Machine à états

La classe `WorkOrderStateMachine` est pure (aucune dépendance à Spring ni à la base). Le service des OT l'appelle pour chaque changement de statut, et la synchronisation de la phase 7 la réutilisera.

```mermaid
stateDiagram-v2
    [*] --> NEW
    NEW --> PLANNED : MANAGE
    NEW --> CANCELLED : MANAGE + commentaire
    PLANNED --> CANCELLED : MANAGE + commentaire
    PLANNED --> IN_PROGRESS : EXECUTE (consignation si criticité A)
    IN_PROGRESS --> WAITING_PARTS : EXECUTE
    WAITING_PARTS --> IN_PROGRESS : EXECUTE
    IN_PROGRESS --> DONE : EXECUTE (rapport, temps, remise en marche)
    DONE --> CLOSED : VALIDATE
    DONE --> IN_PROGRESS : VALIDATE + commentaire (réouverture)
    CLOSED --> [*]
    CANCELLED --> [*]
```

| De | Vers | Droit | Conditions vérifiées par le service |
|---|---|---|---|
| NEW | PLANNED | MANAGE | au moins un technicien affecté et une date prévue |
| NEW, PLANNED | CANCELLED | MANAGE | commentaire obligatoire ; un arrêt ouvert est clos à l'instant de l'annulation |
| PLANNED | IN_PROGRESS | EXECUTE | consignation terminée si l'équipement est de criticité A (422 `LOCKOUT_REQUIRED`) |
| IN_PROGRESS | WAITING_PARTS | EXECUTE | — |
| WAITING_PARTS | IN_PROGRESS | EXECUTE | — |
| IN_PROGRESS | DONE | EXECUTE | action réalisée ; codes cause et remède pour un OT correctif ; au moins un temps saisi, aucun chronomètre en cours ; heure de remise en marche si un arrêt est ouvert |
| DONE | CLOSED | VALIDATE | — |
| DONE | IN_PROGRESS | VALIDATE | commentaire obligatoire ; option « la machine est de nouveau à l'arrêt » |

- **Droits** :
  - MANAGE = `WORK_ORDER_UPDATE_ALL` (responsable) ;
  - EXECUTE = `WORK_ORDER_UPDATE_ALL`, ou `WORK_ORDER_UPDATE_ASSIGNED` sur un OT **affecté** à l'utilisateur ;
  - VALIDATE = `WORK_ORDER_VALIDATE`.
- **Réponses d'erreur** :
  - transition inexistante : 409 `INVALID_TRANSITION`, avec `from`, `to` et `allowed` ;
  - droit manquant : 403 ;
  - condition non remplie : 422 `TRANSITION_PRECONDITION_FAILED`, avec un champ `reason`.
- Chaque transition est **historisée** dans `work_order_status_history` : qui, quand, ancien et nouveau statut, commentaire.
- `allowedTransitions` est renvoyé pour chaque OT et **pour l'utilisateur courant** : le Kanban grise les colonnes interdites.
- **Rang « plus avancé »** (`isMoreAdvanced`) : NEW 0 < PLANNED 1 < CANCELLED 2 < IN_PROGRESS = WAITING_PARTS 3 < DONE 4 < CLOSED 5.
  - CANCELLED se place avant IN_PROGRESS : une annulation n'est possible qu'avant l'exécution, donc si un technicien a démarré hors ligne pendant que le responsable annulait, le démarrage l'emporte.
  - IN_PROGRESS et WAITING_PARTS ont le même rang : la phase 7 les départagera à l'horodatage.
  - La réouverture (DONE → IN_PROGRESS) fait baisser le rang : c'est une décision du responsable, prise en ligne. Une synchronisation ne l'annule pas, puisque le mobile n'envoie que des transitions d'exécution.

### Temps d'arrêt (EF-16)

Le temps d'arrêt d'une machine est l'intervalle `[downtime_start, downtime_end]` de l'OT. Il alimente le MTBF et la disponibilité (phase 5).

1. **Début** :
   - si la DI indique « machine à l'arrêt », l'arrêt commence à l'**heure du constat** saisie par l'opérateur (`observed_at`), pas à l'heure de création de la DI ni de l'OT. L'équipement passe immédiatement « en panne » (DOWN). À la transformation de la DI, l'OT reçoit `downtime_start = observed_at` ;
   - **si la DI indique « machine non arrêtée », il n'y a pas de temps d'arrêt du tout** : `downtime_start` et `downtime_end` restent vides, et l'intervention ne pèse que sur le MTTR (temps passés) ;
   - un OT créé directement peut aussi porter un `downtimeStart`.
2. **Pendant l'intervention** : au démarrage (IN_PROGRESS), un équipement arrêté passe « en maintenance » (UNDER_MAINTENANCE).
3. **Fin** : au passage **DONE**, le technicien saisit l'**heure de remise en marche** (`machineRestartedAt`), obligatoire si un arrêt est ouvert. Elle doit être comprise entre le début de l'arrêt et maintenant (avec une tolérance de 5 min pour l'horloge du téléphone). Elle devient `downtime_end`, et l'équipement repasse **« en marche » (RUNNING) à ce moment-là**.
4. **Clôture** : la clôture (CLOSED) **valide seulement le rapport**. Elle ne change ni le temps d'arrêt ni l'état de l'équipement. Ainsi, une clôture faite deux jours après la réparation ne compte pas ces deux jours comme de l'arrêt et ne fausse pas la disponibilité.
5. **Correction** : début et fin d'arrêt restent **modifiables jusqu'à la clôture** (`PUT /api/work-orders/{id}/downtime`). La fin n'est acceptée qu'une fois l'OT terminé.
6. **Réouverture** (DONE → IN_PROGRESS, réservée à VALIDATE, commentaire obligatoire) :
   - case « la machine est de nouveau à l'arrêt » **cochée** : `downtime_end` est effacé (l'arrêt est rouvert, et commence maintenant s'il n'y en avait pas), et l'équipement repasse DOWN ;
   - **non cochée** : `downtime_end` est conservé, et l'équipement ne change pas (exemple : rapport incomplet à reprendre).
7. **Annulation** d'un OT dont l'arrêt est ouvert : l'arrêt est clos à l'instant de l'annulation (fausse alerte, doublon).

**Exemple** : une presse s'arrête à 08 h 00 ; l'opérateur la signale à 08 h 05 avec un constat à 08 h 00. Le technicien la remet en marche à 10 h 15 et passe l'OT en DONE à 10 h 30. Le responsable clôture le lendemain. Temps d'arrêt = 08 h 00 → 10 h 15 = **135 minutes**.

**Retour à « en marche »** : l'équipement ne repasse RUNNING que si **plus aucun arrêt n'est ouvert** sur lui, qu'il s'agisse d'un autre OT ou d'une autre DI « machine arrêtée » non traitée. Deux opérateurs qui signalent la même panne ne la font pas disparaître si l'une des deux DI est rejetée. Un équipement « hors service » (décision manuelle) n'est jamais modifié automatiquement. L'équipement est lu sous verrou pessimiste pendant ces mises à jour.

### Consignation (EI-07)

- La check-list est **paramétrable par l'administrateur** (`/api/admin/lockout-checklist`). Une étape peut être générique ou propre à une famille d'équipements, et la migration V10 fournit 5 étapes standard (FR/AR).
- À la création d'un OT sur un équipement de **criticité A**, `loto_required` est activé et la check-list est **copiée** sur l'OT, avec des libellés figés.
- La criticité est **réévaluée au démarrage** : un équipement passé en A après la création de l'OT exige aussi la consignation.
- **Règle bloquante** : `PLANNED → IN_PROGRESS` est refusé (422 `LOCKOUT_REQUIRED`) tant que la consignation n'est pas terminée. La terminer (`POST …/lockout/complete`) exige **toutes les étapes cochées et au moins une photo de preuve** (`LOTO_PROOF`). La signature (priorité Should) est facultative.
- La consignation se fait avant le démarrage (statuts NEW et PLANNED). Une réouverture ne la redemande pas : c'est une limite connue, à revoir si l'on veut une nouvelle consignation après chaque réouverture.

## Conséquences

- Les indicateurs de la phase 5 lisent directement `downtime_start` et `downtime_end` sur les OT : un OT sans arrêt ne compte pas comme une panne pour le MTBF.
- La phase 7 réutilise `WorkOrderStateMachine` côté serveur pour rejouer les transitions du mobile et résoudre les conflits avec `isMoreAdvanced`.
- Les temps passés, photos et pièces sont en **ajout seul** (§7.1) : aucun endpoint ne les supprime.
