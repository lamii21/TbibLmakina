# Recette manuelle — TbibLmakina

Ce fichier regroupe les vérifications **à faire à la main**, sur un téléphone et dans un navigateur : tout ce
que les tests automatiques (JUnit/Testcontainers, Vitest, Playwright, `flutter test`, scripts `e2e-*.sh`) ne
peuvent pas prouver seuls. Il s'agit du rendu réel, du tactile, de la caméra, du scan QR, du Wi-Fi et du
câble USB.

La recette complète est faite **en fin de projet (phase 10)**. Chaque phase y ajoute sa check-list au
moment de sa livraison. Cocher au fur et à mesure (`- [x]`) et noter tout écart sous la check-list
concernée, avec la date.

| Phase | Check-list | Support |
|---|---|---|
| 3b | [Portail opérateur, DI, Kanban, planning, clôture](#phase-3b--portail-opérateur-et-kanban) | téléphone (navigateur) + PC |
| 4 | [Préventif et démo IoT](#phase-4--préventif-et-démo-iot) | PC |
| 5b | [Parcours stock](#phase-5b--parcours-stock) | PC |
| 6a | [Mobile : lecture, scan QR et relevé hors ligne](#phase-6a--application-mobile-lecture-scan-et-relevé-hors-ligne) | téléphone Android (USB) + PC |
| 6b | [Mobile : exécution d'un OT hors ligne](#phase-6b--application-mobile-exécution-des-ot-hors-ligne) | téléphone Android (USB) + PC |
| 7 | [Synchronisation : deux téléphones, conflits, retrait d'un OT](#phase-7--synchronisation-hors-ligne-et-conflits) | 2 téléphones Android (ou téléphone + émulateur) + PC |

---

## Préparation commune

**Outils sur le PC (Windows)**

- [ ] Docker Desktop est lancé. Si `docker` est introuvable dans le terminal, ajouter le CLI au PATH de la
      session :
      - PowerShell : `$env:Path += ";C:\Program Files\Docker\Docker\resources\bin"`
      - Git Bash : `export PATH="$PATH:/c/Program Files/Docker/Docker/resources/bin"`
- [ ] `adb` (Android SDK Platform-Tools) répond. Sur ce poste, il est dans
      `C:\Users\lamia\AppData\Local\Android\Sdk\platform-tools\adb.exe` : ajouter ce dossier au PATH ou
      appeler l'exécutable par son chemin complet.
- [ ] Flutter 3.47.9 (`flutter --version`) pour installer l'application mobile.

**Conteneurs d'autres projets**

- [ ] `docker ps` : les conteneurs `sbd-*` occupent les ports 8080, 9000 et 9001, et `kafka` /
      `zookeeper` chargent la machine (tests plus lents, délais dépassés). **Les arrêter à la main avant la
      recette** (`docker stop <nom>`) et les relancer après.
      - Sans les arrêter, il faut décaler les ports de la pile : `API_PORT=28080 MINIO_API_PORT=19000
        MINIO_CONSOLE_PORT=19090 MQTT_WS_PORT=19001` dans `.env`. Il faut alors aussi faire suivre
        `tcp:19000` au lieu de `tcp:9000` dans les commandes `adb reverse` ci-dessous.

**Pile et données de démo**

- [ ] Depuis `main` à jour : `docker compose up --build -d` (le profil `iot` du simulateur est actif par
      défaut via `COMPOSE_PROFILES=iot`).
- [ ] Données fraîches : `.\scripts\demo-reset.ps1 -Yes` (ou `./scripts/demo-reset.sh --yes`). Le script
      se termine par « Prêt : connexion de démo vérifiée ». Chaque check-list précise si elle a besoin d'une
      remise à zéro juste avant.
- [ ] `http://localhost:3000/api/health` répond `{"status":"UP","database":"UP"}`.

**Comptes de démo** (mot de passe commun `Demo@2026!`)

| Rôle | Compte | Utilisé pour |
|---|---|---|
| Administrateur | `youssef.elamrani@atlas-demo.test` | révoquer les sessions, PIN, modèles |
| Responsable maintenance (CAS) | `khadija.benjelloun@atlas-demo.test` | DI, OT, Kanban, planning, alertes |
| Technicien (CAS) | `imane.berrada@atlas-demo.test` | application mobile, OT de CAS-TRN-03 |
| Technicien (CAS) | `hamza.ouazzani@atlas-demo.test` | OT créé depuis la DI du portail |
| Magasinier (CAS) | `nadia.fassi@atlas-demo.test` | alertes de stock, demandes d'achat |
| Opérateurs (portail) | matricules `OP-0001`, `OP-0002`, PIN `4739` | DI par QR |

**Téléphone : Wi-Fi ou câble**

- *Wi-Fi* (QR imprimés, portail opérateur) : PC et téléphone sur le même réseau.
  - [ ] Lancer `.\scripts\detect-ip.ps1` : `PUBLIC_HOST` prend l'IP Wi-Fi du PC.
  - [ ] Mettre `DEMO_ALLOW_HTTP_COOKIE=true` dans `.env` (sinon chaque rechargement redemande le PIN).
  - [ ] `docker compose up -d`.
  - [ ] Réimprimer les étiquettes après un changement de réseau.
- *Câble USB* (application mobile, Wi-Fi d'école qui isole les appareils) :
  - [ ] Activer le débogage USB, puis `adb devices` doit afficher « device » (pas « unauthorized »).
  - [ ] `adb reverse tcp:3000 tcp:3000` (API et web, via nginx).
  - [ ] `adb reverse tcp:9000 tcp:9000` (MinIO : photos et documents).
  - [ ] `adb reverse --list` doit lister les deux.
  - **Le tunnel disparaît** après un débranchement ou un `adb kill-server`. L'app affiche alors « pas de
    connexion au serveur » : vérifier `adb reverse --list` et recréer `tcp:3000` et `tcp:9000`.
  - Pour couper le réseau de l'app pendant un test : `adb reverse --remove tcp:3000`. Couper le Wi-Fi ne
    coupe pas le tunnel USB. Après l'avoir rétabli, appuyer sur « Synchroniser » : le téléphone ne voit pas
    de « retour du réseau ».

---

## Phase 3b — Portail opérateur et Kanban

**Préparation** : réseau Wi-Fi (voir plus haut), `DEMO_ALLOW_HTTP_COOKIE=true`, données fraîches
(`demo-reset`).
- [ ] Imprimer (ou afficher à l'écran) l'étiquette QR de **CAS-PRS-03** : Équipements → CAS-PRS-03 → onglet
      QR code. L'URL doit commencer par `http://<PUBLIC_HOST>:3000/q/`.
- [ ] Sur le PC, se connecter en **Khadija** et ouvrir **Demandes d'intervention**.

**Opérateur (téléphone)**
- [ ] Scanner le QR. Le portail s'ouvre sur « Signaler une panne » (matricule + pavé).
- [ ] `OP-0001`, puis un PIN faux (`1111`) : « Matricule ou PIN incorrect. » s'affiche et le PIN s'efface.
- [ ] `4739` : connexion automatique au 4e chiffre. L'écran affiche « Connecté : Fatima Zahra Idrissi ·
      OP-0001 » et la machine CAS-PRS-03.
- [ ] Étape 1 : « Oui, arrêtée ». L'urgence passe à « Haute ».
- [ ] Étape 2 : « + Fuite », prendre une photo, choisir « Il y a 15 min ».
- [ ] Étape 3 : vérifier puis « Envoyer ». Le numéro **DI-2026-…** s'affiche.
- [ ] « Mes demandes » : la DI apparaît au statut « Nouvelle ».
- [ ] Passer en **العربية** : l'écran passe de droite à gauche, les chiffres du pavé restent dans l'ordre.

**Responsable (PC)**
- [ ] Dans les 30 s, la cloche affiche **1**, puis « DI-2026-… : panne signalée sur CAS-PRS-03 ». Le clic
      ouvre la DI (photo visible, « Machine à l'arrêt »).
- [ ] « Créer l'OT » : type Correctif, date prévue maintenant, technicien **Hamza Ouazzani**. L'OT est
      « Planifié » et la DI « Transformée en OT ».
- [ ] Sur le téléphone, « Mes demandes » affiche « Prise en charge : ordre de travail OT-… ».
- [ ] Ordres de travail → **Kanban** :
  - Clôturé et Annulé sont masqués par défaut ; « Afficher les OT terminés » les montre.
  - À 1440 px, les 5 colonnes actives tiennent sans défilement horizontal.
  - Pendant le glisser de la carte, seules les colonnes autorisées (« En cours », « Annulé » si affiché)
    restent actives, les autres sont grisées.
- [ ] Planning : la carte apparaît sur la ligne de Hamza ; la glisser vers demain la replanifie.

**Technicien (PC ou téléphone, Hamza)**
- [ ] La cloche signale l'OT affecté. Ouvrir la fiche OT, puis **Démarrer**.
- [ ] Onglet Temps : démarrer puis arrêter le chronomètre, ou saisir un temps.
- [ ] Onglet Rapport : une cause, un remède, l'action réalisée, puis Enregistrer.
- [ ] Onglet Photos : une photo « après » et une signature.
- [ ] **Terminer** en saisissant l'heure de remise en marche. CAS-PRS-03 repasse « En marche ».

**Clôture et réouverture (Khadija)**
- [ ] **Clôturer** l'OT. Dans l'historique, la frise montre toutes les transitions.
- [ ] Sur un autre OT terminé, **Rouvrir** avec un commentaire et « La machine est de nouveau à l'arrêt » :
      la fin d'arrêt est effacée et l'équipement repasse « En panne ».
- [ ] Consignation : un OT « Planifié » sur une machine de criticité A refuse « Démarrer » tant que les
      étapes et la photo de preuve manquent.

**Limitation par IP** (facultatif, bloque le portail 10 min)
- [ ] Enchaîner des PIN faux sur des matricules inventés. Au 21e essai, le portail affiche « Trop d'essais,
      réessayez dans 10 minutes » (en arabe : « محاولات كثيرة جدًا، أعد المحاولة بعد … »). Sous Docker
      Desktop, ce budget est partagé par tous les téléphones (ADR 0008). Redémarrer l'API le remet à zéro.

**Résultat attendu** : une panne signalée au téléphone par QR suit la chaîne DI → OT → exécution → clôture,
avec l'équipement qui passe En panne puis En marche, et l'interface fonctionne en français et en arabe.

---

## Phase 4 — Préventif et démo IoT

**Préparation** : données fraîches (`demo-reset`), simulateur lancé (`docker compose ps` montre
`simulator` et `mosquitto`). Compte **Khadija**. Le scénario automatique équivalent est
`./scripts/e2e-iot.sh` ; cette check-list vérifie le rendu et la démo devant un public.

**Plans préventifs**
- [ ] **Préventif** : 8 plans. « Contrôle sécurité mensuel (arrêt d'urgence, barrages immatériels) »
      (CAS-PRS-02) est **En retard**, en rouge.
- [ ] Fiche d'un plan : échéance calculée, rythme du compteur (plan par compteur ou mixte), gamme, OT
      générés. « Générer l'OT maintenant » crée un OT préventif, et un second clic ne crée pas de doublon.
- [ ] « Nouveau plan » par compteur : ajouter un contrôle, une mesure avec seuils et une photo, puis
      réordonner les étapes à la souris, au doigt et au clavier (Espace puis flèches).
- [ ] **Calendrier de charge** : 3 mois en carte de chaleur, filtre par site, détail d'un jour (plans
      projetés et OT ouverts).

**Démo IoT**
- [ ] Fiche **CAS-CMP-01** → Compteurs → « Courbe » : moyenne, bande min-max, période 24 h / 7 j / 30 j.
- [ ] `docker compose exec simulator python -m simulator.ctl accelerate --scale 1440` (1 minute = 1 jour) :
      en quelques minutes, la vidange de CAS-CMP-01 (due à +48 h de marche) génère un OT préventif, et une
      notification « OT préventif généré » apparaît. Revenir en temps réel avec `accelerate --scale 1`.
- [ ] `docker compose exec simulator python -m simulator.ctl drift CAS-PRS-01 --rate 30` : la température
      dépasse le seuil de 60 °C. Une alerte apparaît dans **Alertes de seuil**, la pastille s'allume à côté de
      la cloche, et la courbe montre le seuil en pointillés.
- [ ] « Prendre en compte », puis « Créer une DI » : la DI (source IOT) arrive dans la boîte de réception.
- [ ] `docker compose exec simulator python -m simulator.ctl reset CAS-PRS-01` : l'alerte passe
      « Résolue » au retour dans les seuils.

**Gamme sur l'OT**
- [ ] Sur un OT préventif en cours, onglet **Gamme** : saisir une mesure hors seuil. Elle s'affiche en rouge
      (« Hors seuil »), et « Créer une DI » depuis l'étape fonctionne.
- [ ] « Terminer » est refusé tant qu'une étape manque.
- [ ] Les mêmes écrans en arabe : RTL, unités et valeurs lisibles.

**Résultat attendu** : le préventif se génère seul (calendrier ou compteur), une dérive simulée lève une
alerte traçable jusqu'à la DI, et la gamme bloque Terminé tant qu'elle est incomplète.

---

## Phase 5b — Parcours stock

**Préparation** : données fraîches (`demo-reset`) juste avant, car le scénario consomme le stock de
`GRS-BRO-400` : 4 en stock, seuil 3, compatible avec CAS-TRN-03. Deux sessions (ou deux navigateurs) :
**Imane** et **Nadia**, plus **Khadija** pour les coûts.

- [ ] Imane ouvre son OT en cours « Roulements de broche tour bi-broche » (CAS-TRN-03), onglet **Pièces**,
      « Ajouter une pièce », puis sort **2 × GRS-BRO-400**.
- [ ] Fiche pièce GRS-BRO-400 : le stock passe de **4 à 2**, sous le seuil de 3. Le journal montre la sortie
      sur l'OT.
- [ ] Khadija voit le **coût des pièces** de l'OT augmenter (résumé et onglet Pièces, en MAD).
- [ ] Nadia reçoit la notification « GRS-BRO-400 sous le seuil ». Dans **Stock → Alertes de stock**, la
      pièce apparaît avec sa **DA automatique** en brouillon.
- [ ] **Demandes d'achat** : « Envoyer », puis « Réceptionner » (quantité livrée, prix facturé). Le stock et
      le PMP sont à jour.
- [ ] **Réceptions** : taper ou scanner une référence, puis Entrée (une douchette se comporte comme un
      clavier) ; une référence inconnue bascule sur la recherche. Renvoyer la même saisie ne crée pas de
      doublon.
- [ ] **Inventaire** sur une pièce : l'écart s'affiche avant validation et le motif est obligatoire.
- [ ] Transfert d'urgence (Nadia) depuis l'onglet Pièces d'un OT : choix de l'OT source parmi ceux qui
      réservent la pièce, motif obligatoire.
- [ ] Point de commande d'une pièce : formule et source du délai affichées (EI-14).
- [ ] Un technicien ne voit **aucun coût** ; les mêmes écrans en arabe : RTL, quantités en chiffres latins.

**Résultat attendu** : une sortie sur OT met à jour stock, coût de l'OT et alerte de seuil, et la DA
automatique suit son cycle brouillon → envoyée → reçue.

---

## Phase 6a — Application mobile : lecture, scan et relevé hors ligne

**Préparation** : données fraîches, téléphone **par câble** (tunnel `adb reverse` `tcp:3000` et `tcp:9000`),
`cd mobile && flutter run` (la première compilation est longue).

**Connexion d'Imane**
- [ ] Bascule FR / العربية sur l'écran de connexion : le texte passe de droite à gauche.
- [ ] Connexion `imane.berrada@atlas-demo.test` / `Demo@2026!`.

**Mes OT**
- [ ] « Roulements de broche tour bi-broche » (CAS-TRN-03) est dans « Aujourd'hui » avec ses badges ;
      l'indicateur est vert « À jour ».
- [ ] Ouvrir l'OT : l'arrêt machine en cours, les temps passés et ROU-7014 avec 2 sorties sont visibles.
- [ ] Toucher l'équipement : le dossier médical s'ouvre (« En panne », compteurs, historique, pièces
      compatibles).

**Synchronisation**
- [ ] L'indicateur ouvre l'écran Synchronisation : heure de dernière synchro, « Tout est envoyé ».
- [ ] « Synchroniser » affiche « Synchronisation terminée ».

**Scan QR hors ligne**
- [ ] Couper l'accès : `adb reverse --remove tcp:3000`. « Synchroniser » affiche « Hors ligne : les
      saisies seront envoyées au retour du réseau ».
- [ ] Scanner le QR de CAS-TRN-03 (étiquette ou QR de la fiche web) : la fiche s'ouvre sans réseau.
- [ ] « Saisir le code » avec `cas-trn-03` ouvre la même fiche.
- [ ] Une autre machine de CAS s'ouvre aussi, sans compteurs, avec un message indiquant qu'ils arriveront
      à la prochaine synchro.
- [ ] Un QR inconnu affiche « Machine inconnue sur ce téléphone ».

**Relevé de compteur hors ligne, puis synchro**
- [ ] Sur CAS-TRN-03, saisir une valeur plus basse que l'actuelle : refusée (« Un compteur ne recule
      pas »).
- [ ] Une valeur plus haute : enregistrée et affichée tout de suite. Mes OT passe à l'orange « 1 en
      attente », et l'écran Synchronisation liste « Relevé de compteur ».
- [ ] Fermer l'app et la rouvrir hors ligne : Imane est toujours connectée, toujours « 1 en attente ».
- [ ] `adb reverse tcp:3000 tcp:3000`, puis « Synchroniser » : l'indicateur repasse au vert.
- [ ] Sur le web, CAS-TRN-03 → Compteurs : le relevé apparaît.

**Facultatif**
- [ ] Changement de technicien avec une saisie en attente : se déconnecter, puis connecter un autre
      technicien. Le refus nomme Imane, donne le nombre de saisies et dit quoi faire.
- [ ] Documents (Wi-Fi seulement, URL MinIO signées sur `PUBLIC_HOST`) : ouvrir un document avec le
      réseau, puis le rouvrir hors ligne.

**Résultat attendu** : tout le périmètre du technicien se consulte hors ligne, y compris par scan QR. Un
relevé saisi hors ligne survit au redémarrage de l'app et part à la synchro.

---

## Phase 6b — Application mobile : exécution des OT hors ligne

**Préparation**
- [ ] Données fraîches (`demo-reset`), puis attendre 1 à 2 minutes. Le générateur crée l'OT préventif
      « Contrôle sécurité mensuel » de CAS-PRS-02 (criticité A), affecté à Imane.
- [ ] Tunnel vérifié (`adb reverse --list` : `tcp:3000` et `tcp:9000`), app installée par
      `cd mobile && flutter run`.
- [ ] Connexion d'Imane ; l'indicateur est vert.
- [ ] Facultatif : le scénario automatique tourne aussi sur le téléphone avec
      `flutter test integration_test -d <id>` (`flutter devices`).

**1. OT de CAS-TRN-03 exécuté hors ligne jusqu'à Terminé**
- [ ] Couper le réseau : `adb reverse --remove tcp:3000`.
- [ ] Ouvrir « Roulements de broche tour bi-broche » (En cours). Terminé est grisé, et la liste affiche ce
      qui manque : compte rendu, codes, heure de remise en marche.
- [ ] Démarrer le chronomètre : Terminé demande de l'arrêter. Après 1 à 2 minutes, l'arrêter. Une ligne de
      temps apparaît avec la marque « en attente ».
- [ ] Sortir 1 × ROU-7014.
- [ ] Choisir la cause et le remède, rédiger le compte rendu, puis enregistrer.
- [ ] Remise en marche : « Maintenant ».
- [ ] Ajouter une photo après intervention et la signature.
- [ ] Terminé devient actif : confirmer. L'OT est Terminé en local, et l'indicateur est orange avec les
      opérations en attente.
- [ ] Fermer complètement l'app puis la rouvrir : l'OT est toujours Terminé, la file est intacte.

**2. Retour du réseau, puis vérification sur le web**
- [ ] `adb reverse tcp:3000 tcp:3000`, puis Synchronisation → « Synchroniser » : l'indicateur passe au vert.
- [ ] Sur le web, en **Khadija**, l'OT montre :
  - le statut Terminé ;
  - le temps passé ;
  - les codes et le compte rendu ;
  - la photo et la signature ;
  - dans l'onglet Pièces, la sortie de ROU-7014 et son coût.
- [ ] La fin de l'arrêt est l'heure saisie sur le téléphone (corrigée de l'écart d'horloge), et CAS-TRN-03
      est de nouveau En marche.
- [ ] Facultatif, refus de stock : avant de resynchroniser, épuiser ROU-7014 sur le web. La sortie est en
      échec (« Stock insuffisant ») dans l'écran Synchronisation, mais le rapport et Terminé partent quand
      même. Nadia reçoit la notification d'écart de stock.

**3. Jeton révoqué**
- [ ] Hors ligne, saisir quelque chose (par exemple un relevé) : au moins une opération en attente.
- [ ] Sur le web, en **Youssef** (admin), fiche d'Imane → « Déconnecter tous les appareils ». Swagger fait
      la même chose avec `POST /api/admin/users/{id}/revoke-sessions`.
- [ ] Rétablir le tunnel, puis « Synchroniser » : l'app redemande la connexion et indique que la saisie
      en attente sera envoyée.
- [ ] Reconnecter Imane : la file part, rien n'est perdu.

**4. Consignation sur une machine de criticité A (CAS-PRS-02)**
- [ ] Ouvrir l'OT préventif « Contrôle sécurité mensuel » (Planifié). Démarrer est grisé, et la liste
      indique « consignation validée ».
- [ ] Passer en arabe dans les Réglages : affichage de droite à gauche, codes et chiffres en chiffres
      latins.
- [ ] Cocher chaque étape et prendre la photo de preuve. « Valider la consignation » devient actif :
      valider, puis démarrer.
- [ ] Gamme :
  - cocher les 2 cases ;
  - saisir d'abord une mesure hors seuil (250 ms) : elle s'affiche en rouge ;
  - la corriger dans 0–200 ms ;
  - prendre la photo de l'étiquette.
- [ ] Rapport et temps, puis Terminé.
- [ ] Synchroniser, puis vérifier sur le web : check-list de consignation, photo de preuve, gamme complète.

**5. DI rapide**
- [ ] Scanner une machine, puis « Signaler une panne » : urgence, « machine à l'arrêt », une photo.
- [ ] Après la synchro, la DI est dans la boîte de réception de Khadija et la machine est En panne.

**Résultat attendu** : un OT s'exécute entièrement sans réseau, survit au redémarrage de l'app, et part au
retour du réseau avec les bonnes heures. Une sortie de pièce refusée ne bloque pas le reste. Un jeton
révoqué redemande la connexion sans perdre la file. La consignation bloque le démarrage d'une machine A.

## Phase 7 — Synchronisation hors ligne et conflits

> Application mobile : phase 7b-1 (téléchargement incrémental, bandeaux de conflit et de retrait, envoi en
> parallèle). Les décisions se prennent dans la page web **Conflits de synchro** (7b-2, menu Interventions,
> responsable) : sous chaque bouton, l'effet exact de la décision est écrit.

**Préparation**
- [ ] Données fraîches (`demo-reset`). Deux appareils : téléphone USB (`adb reverse tcp:3000 tcp:3000`) et
      émulateur (`API_BASE_URL=http://10.0.2.2:3000/api`), ou deux téléphones.
- [ ] Sur le web, en **Khadija**, créer un OT correctif sur une machine de criticité C de CAS, affecté à
      **Imane et Hamza**, puis le planifier.
- [ ] Imane sur l'appareil 1, Hamza sur l'appareil 2 ; synchroniser les deux : l'OT est présent partout.

**1. Deux techniciens hors ligne sur le même OT (~20 saisies)**
- [ ] Mode avion sur les deux appareils.
- [ ] Imane : démarrer, 3 temps, 2 photos, cause + remède + compte rendu « Roulement changé ».
- [ ] Hamza : démarrer, 3 temps, 2 photos, compte rendu « Courroie retendue ».
- [ ] Remettre le réseau sur l'appareil d'Imane et synchroniser, puis sur celui de Hamza.
- [ ] Sur le web : 6 temps et 4 photos, aucun doublon. Le compte rendu est celui d'Imane.
- [ ] Sur le téléphone de Hamza, après « Synchroniser », la fiche de l'OT montre le bandeau orange « Une
      saisie attend la décision du responsable ». Il disparaît après la décision (synchro suivante).
- [ ] Khadija reçoit une notification « conflit de synchronisation » : un clic ouvre le conflit dans la page
      des conflits. La pastille orange de l'en-tête compte les conflits ouverts, et la fiche de l'OT
      affiche le bandeau « 1 conflit de synchronisation ouvert sur cet OT » avec le lien vers la liste
      filtrée.
- [ ] Le panneau montre le compte rendu : valeur lue par le téléphone (« (vide) »), saisie de Hamza, valeur
      du bureau. Modifier le compte rendu sur le web puis rouvrir le conflit : la « valeur actuelle »
      apparaît, avec l'avertissement.
- [ ] « Appliquer la saisie du technicien » (sans commentaire, accepté) : le compte rendu devient celui de
      Hamza. Dans un second onglet resté ouvert, une seconde décision affiche « Ce conflit a déjà été
      tranché » et la liste se recharge.
- [ ] Un code de panne en conflit s'affiche « CODE · libellé » ; une case de gamme « cochée / non cochée » ;
      une mesure hors seuils en rouge, avec « hors seuils » écrit.

**2. Retour en arrière décidé au bureau (cas A)**
- [ ] Imane passe l'OT à Terminé en ligne, puis coupe le réseau.
- [ ] Hamza, resté hors ligne depuis avant Terminé, saisit un temps puis passe aussi l'OT à Terminé.
- [ ] Khadija rouvre l'OT sur le web (Terminé → En cours, avec commentaire).
- [ ] Hamza resynchronise : l'OT reste **En cours** sur le web, son temps est bien enregistré, et un
      conflit « retour en arrière » apparaît : le panneau montre la décision du bureau et le passage demandé
      par Hamza, avec l'heure de saisie.
- [ ] « Appliquer la saisie du technicien » sans commentaire : refusé, « Un commentaire est obligatoire. ».
      Avec un commentaire : l'OT repasse à Terminé, et le commentaire est dans l'historique de l'OT.
- [ ] Variante : vider le compte rendu sur le web avant de décider. « Appliquer » affiche le motif traduit
      (« Complétez le rapport… ») et le conflit reste ouvert.

**3. OT annulé pendant le travail hors ligne**
- [ ] Nouvel OT planifié pour Imane, synchronisé ; mode avion ; Imane démarre et saisit un temps.
- [ ] Khadija annule l'OT sur le web (« Doublon »).
- [ ] Imane resynchronise : l'OT reste Annulé, avec 2 conflits (travail sur OT annulé, ajout tardif).
- [ ] Le panneau de l'annulation annonce, sous « Appliquer la saisie du technicien », « Conserve aussi 1
      ajout lié ».
- [ ] « Appliquer », avec un commentaire : l'OT est réactivé En cours **et** l'ajout tardif est tranché
      automatiquement « Appliquer », commentaire « Suite à la réactivation de l'OT » ; le temps reste sur
      l'OT. Les réservations de pièces libérées par l'annulation ne sont pas recréées.
- [ ] Refaire le scénario et choisir « Garder la version du bureau » sur l'annulation : l'OT reste Annulé et
      l'ajout tardif reste **ouvert**. « Garder la version du bureau » dessus retire le temps.

**4. Technicien retiré d'un OT**
- [ ] Khadija retire Hamza des affectations d'un OT (il ne reste qu'Imane).
- [ ] Hamza synchronise : l'OT **disparaît** de sa liste ; il reste chez Imane.
- [ ] Le réaffecter : l'OT revient chez Hamza au téléchargement suivant.
- [ ] Saisies en attente : Hamza, en mode avion, saisit un temps et une photo sur l'OT. Khadija le retire
      ensuite de l'OT. Hamza saisit encore un temps (après le retrait), puis resynchronise :
  - l'OT reste sur son téléphone avec le bandeau rouge « Vous avez été retiré de cet OT » ;
  - le temps et la photo saisis **avant** le retrait sont sur le web, avec 2 conflits « ajout tardif »
    (« ajouté par Hamza avant son retrait de l'OT ») ; ils ne sont pas tranchés si l'OT est par ailleurs
    réactivé (la règle des ajouts liés ne vaut que pour une annulation) ;
  - le temps saisi **après** le retrait est en échec dans l'écran Synchronisation : « Retiré de cet OT ».

**4 bis. Sortie de pièce puis Terminé sur le même OT**
- [ ] Hors ligne, sur un OT en cours : sortir une pièce disponible, puis passer à Terminé (rapport complet).
      Saisir aussi un temps sur un autre OT.
- [ ] Resynchroniser : la sortie est acceptée (onglet Pièces sur le web) **et** l'OT est Terminé.
- [ ] Sortie d'un technicien retiré : « Garder la version du bureau » garde le mouvement ; le panneau dit
      « faites un retour en magasin » et mène à l'onglet Pièces de l'OT.
- [ ] En arabe : la page des conflits passe en RTL, les numéros d'OT, codes et quantités restent en LTR.
- [ ] Refaire avec une pièce épuisée sur le web : la sortie est en échec (« Stock insuffisant ») et l'OT
      passe quand même à Terminé.

**5. Curseur expiré (410)**
- [ ] Swagger, connecté en technicien : `GET /api/sync/changes` sans curseur renvoie `full: true` et un
      `cursor` de la forme `v1.<nombre>`.
- [ ] Avec `cursor=v1.1` (date très ancienne) : 410 `SYNC_CURSOR_EXPIRED`. Avec `cursor=abc` : 400
      `SYNC_CURSOR_INVALID`.
- [ ] Sur le téléphone, un 410 déclenche un téléchargement complet **sans vider** la file en attente.
      C'est difficile à provoquer à la main (30 jours sans synchro) : c'est couvert par `downloader_test` et
      par le test de bout en bout `E2E_API_URL=http://localhost:8080/api flutter test test/e2e`.

**Résultat attendu** : deux techniciens hors ligne sur le même OT ne perdent aucune saisie et ne créent
aucun doublon. Seul un vrai conflit va au responsable, qui le tranche. Une réouverture décidée au bureau
n'est pas annulée par un téléphone resté sur l'ancienne situation. Un OT retiré disparaît du téléphone, sauf
s'il garde des saisies à envoyer : celles d'avant le retrait arrivent au responsable, les autres sont refusées.
