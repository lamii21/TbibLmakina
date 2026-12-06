# ADR 0010 — Génération des OT préventifs et acteur « système »

- **Statut** : Acceptée
- **Date** : 2026-12-06
- **Exigences** : EF-20 à EF-24, EI-15, §7.1

## Contexte

La phase 4 génère des OT préventifs sans action humaine : une tâche planifiée parcourt les plans et crée un OT quand l'échéance approche (EF-22). Trois questions structurent ce module :

1. **Qui crée l'OT ?** `work_orders.created_by` et `work_order_status_history.changed_by` sont NOT NULL depuis V5 : il faut un auteur, alors qu'aucun utilisateur n'agit.
2. **Comment garantir qu'un plan ne produit jamais deux OT ouverts**, même si deux instances de l'API tournent, si la tâche planifiée croise un « générer maintenant » du responsable, ou si deux relevés de compteur arrivent en même temps ?
3. **Comment calculer la prochaine échéance** pour un plan par calendrier, par compteur ou mixte (« le premier atteint ») ?

## Décision

### Acteur système : colonnes nullables

`work_orders.created_by` et `work_order_status_history.changed_by` deviennent **nullables** ; NULL signifie « système », comme `meter_readings.recorded_by` pour l'IoT (ADR 0005). Une contrainte `ck_work_orders_system_creator` n'autorise `created_by IS NULL` que pour `type = 'PREVENTIVE'`. Le web affiche déjà « Système » quand l'auteur est absent.

Un faux compte « système » a été écarté : il faudrait l'exclure de la connexion, du RBAC, des listes de techniciens et de l'audit, et il deviendrait une cible.

L'audit (`audit_log.actor_id`) et les notifications acceptent déjà un acteur nul.

### Aucun doublon, à deux niveaux

1. **Une seule exécution à la fois** : la tâche `PreventiveGenerationJob` (toutes les 15 min par défaut, `PREVENTIVE_GENERATION_INTERVAL`, 1 min en profil `demo`) prend `pg_try_advisory_xact_lock` dans une transaction englobante. Si une autre instance le détient, le passage est sauté. Pas de ShedLock : un verrou consultatif PostgreSQL suffit et n'ajoute ni dépendance ni table.
2. **La base refuse le doublon** : chaque plan est traité dans sa propre transaction, sous `SELECT … FOR UPDATE` sur la ligne du plan, et l'index unique partiel
   `uq_work_orders_open_preventive ON work_orders (preventive_plan_id) WHERE type = 'PREVENTIVE' AND status IN ('NEW','PLANNED','IN_PROGRESS','WAITING_PARTS') AND deleted_at IS NULL`
   rend impossible un second OT ouvert pour le même plan, quel que soit le chemin (tâche, « générer maintenant », plusieurs instances). Une violation de cet index est traitée comme « déjà généré ».

Conséquence : rouvrir (DONE → IN_PROGRESS) un OT préventif alors qu'un OT plus récent du même plan est déjà ouvert est refusé par 422 `TRANSITION_PRECONDITION_FAILED`, `reason = PREVENTIVE_SUPERSEDED`.

### OT préventif

- `type = PREVENTIVE`, `preventive_plan_id` renseigné, `created_by = NULL`, **sans DI ni temps d'arrêt** ; même machine à états que les autres OT (ADR 0009), consignation comprise pour un équipement de criticité A.
- La gamme du plan (`plan_tasks`) est **copiée** dans `work_order_tasks` à la génération : modifier le plan ensuite ne change pas les OT déjà générés.
- Avec un technicien par défaut, l'OT est créé PLANNED (affectation + notification `WORK_ORDER_ASSIGNED`) ; sinon il reste NEW et les responsables du site reçoivent `PREVENTIVE_WORK_ORDER_GENERATED`.
- Passage DONE refusé tant que la gamme n'est pas remplie : 422 `TRANSITION_PRECONDITION_FAILED`, `reason = TASKS_INCOMPLETE`.

### Calcul de l'échéance

Classe pure `PreventiveSchedule`, sans Spring ni base, testée unitairement :

| Déclencheur | Référence | Prochaine échéance | Génération quand | Retard |
|---|---|---|---|---|
| Calendrier | date de fin (`actual_end`, fuseau de l'organisation) du dernier OT DONE ou CLÔTURÉ du plan, sinon `start_date` | référence + N jours / semaines / mois | aujourd'hui ≥ échéance − délai d'anticipation | « en retard de X jours » |
| Compteur | `work_orders.meter_value_at_completion` du dernier OT DONE ou CLÔTURÉ, sinon `meter_start_value` | référence + pas du plan | valeur courante ≥ échéance − rythme moyen (30 j) × délai d'anticipation | « en retard de X h / cycles » |
| Mixte | les deux | la première atteinte | l'une ou l'autre condition | les deux indicateurs |

- `start_date` et `meter_start_value` sont la **référence de départ** du plan (dernier entretien connu, ou date et valeur au moment de la création).
- La valeur du compteur au passage DONE est figée sur l'OT (`meter_value_at_completion`) et le relevé correspondant est référencé (`completion_reading_id`), ce qui le protège de la purge des relevés IoT (ADR 0012). Une réouverture efface ces deux champs.
- Le **rythme moyen** d'un compteur est (dernière valeur − valeur il y a 30 jours) ÷ nombre de jours, à partir des relevés persistés et de la valeur courante ; sans données suffisantes, seul « valeur atteinte » déclenche.
- Les colonnes `next_due_date` / `next_due_meter_value` de V4 sont un cache, recalculé à chaque passage de la tâche et à chaque modification du plan.

### Charge prévisionnelle (EF-24)

`GET /api/preventive/forecast` projette sur 3 mois au plus : chaque occurrence suppose que l'entretien précédent est fait à son échéance ; pour un compteur, les dates sont projetées au rythme moyen des 30 derniers jours. Un OT préventif déjà ouvert remplace la première occurrence projetée de son plan.

## Conséquences

- Migration V11 : colonnes nullables, contrainte `ck_work_orders_system_creator`, index `uq_work_orders_open_preventive`, `meter_value_at_completion` et `completion_reading_id` sur `work_orders`, nouveaux champs du plan (`description`, `required_skills`, `default_technician_id`, `start_date`, `meter_start_value`), types d'étape de gamme.
- Aucune nouvelle permission : `PREVENTIVE_READ` / `PREVENTIVE_WRITE` (matrice §3.1) ; la saisie de la gamme suit les droits d'exécution de l'OT (`WorkOrderAccess`).
- `PreventiveGenerationIT` lance 8 générations simultanées pour le même plan et vérifie qu'un seul OT existe.
- Toute instance supplémentaire de l'API est sans danger pour la génération (verrou + index).
