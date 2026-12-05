# ADR 0008 — Connexion des opérateurs par matricule et PIN

- **Statut** : Acceptée
- **Date** : 2026-12-04
- **Exigences** : EF-10, ENF-20, ENF-21

## Contexte

L'opérateur de production signale une panne en scannant le QR code de la machine avec un téléphone (EF-10). Taper un e-mail et un mot de passe de 10 caractères au pied d'une presse n'est pas réaliste. Il faut une connexion courte, mais un PIN à 4 chiffres n'a que 10 000 combinaisons : il faut le protéger contre les essais en masse, et une session PIN ne doit jamais ouvrir l'accès au reste de l'application.

## Décision

### Matricule et PIN

- Chaque utilisateur peut avoir un **matricule** (`users.employee_number`, unique sans tenir compte de la casse parmi les comptes actifs).
- Un **PIN à 4 chiffres** n'est autorisé que pour un compte qui a le rôle OPERATOR et un matricule (contrainte en base `ck_users_pin_requires_employee_number`). Il est haché en **Argon2id**, comme les mots de passe, et n'est jamais renvoyé par l'API (`hasPin`, `pinLocked`, `pinUpdatedAt` seulement).
- L'administrateur le définit ou le réinitialise : `PUT /api/admin/users/{id}/pin`, `DELETE …/pin`. Une réinitialisation **révoque les sessions PIN** ouvertes, car le PIN est peut-être compromis. Si le compte perd le rôle OPERATOR ou son matricule, le PIN est supprimé.
- `PinPolicy` refuse les PIN triviaux :
  - 4 chiffres identiques (1111) ;
  - suites croissantes ou décroissantes (1234, 9876) ;
  - motifs `abab` (1212) et `aabb` (1122) ;
  - colonnes et diagonales du pavé numérique (2580, 1470, 1590…) ;
  - quelques PIN très fréquents (1004, 2000…).

  Le seeder de démo passe par la même politique. Le PIN de démo est **4739** (variable `DEMO_PIN`).

### Connexion `POST /api/auth/pin-login`

- **Réponse identique** que le matricule existe ou non. Un matricule inconnu, un compte sans PIN ou un PIN faux donnent tous le même 401 `INVALID_CREDENTIALS`, avec le même coût de calcul (hash factice).
- **Verrouillage du compte** après 5 échecs, pendant 15 min (423 `ACCOUNT_LOCKED`). Le compteur du PIN est **distinct** de celui du mot de passe : un compte multi-rôles verrouillé côté PIN garde sa connexion par e-mail.
- **Verrouillage « fantôme »** : un matricule inconnu a lui aussi un compteur d'échecs et passe en 423 au 5e échec. Le 423 ne révèle donc pas l'existence d'un matricule.
- **Limitation par adresse IP** : au plus 20 échecs par adresse sur une fenêtre glissante de 10 minutes, **toutes cibles confondues** (429 `TOO_MANY_ATTEMPTS` + en-tête `Retry-After`). Le verrouillage par compte ne suffit pas : un attaquant essaierait le même PIN sur tous les matricules. Seuls les échecs comptent, pour ne pas bloquer plusieurs opérateurs qui se connectent depuis le même poste à la relève.

### Portée de la session

- Le jeton émis porte le claim `auth_method=pin`, le seul rôle **OPERATOR** et ses seules permissions (`EQUIPMENT_READ`, `WORK_REQUEST_CREATE`, `WORK_REQUEST_READ_OWN`), **même si le compte a d'autres rôles**.
- L'API le **vérifie à chaque requête** : pour un jeton `pin`, le convertisseur JWT de `SecurityConfig` ne garde que les autorités d'OPERATOR. Un jeton PIN mal émis ou forgé ne peut pas obtenir plus. `GET /api/auth/me` renvoie la portée réduite, et le menu web suit.
- **Session longue** : le refresh token d'une session PIN dure **30 jours** (`app.security.pin.session-ttl`), en cookie HttpOnly pour le portail web. La colonne `refresh_tokens.auth_method` conserve la méthode : un refresh ne produit jamais qu'un jeton OPERATOR. Si le PIN est retiré ou si le rôle OPERATOR est perdu, la session prend fin au refresh suivant.

### Adresse IP fiable

La limitation par IP n'a de sens que si l'adresse ne peut pas être usurpée :

- `server.forward-headers-strategy: native` : la valve Tomcat `RemoteIpValve` ne lit `X-Forwarded-For` que pour une requête venue d'un **proxy de confiance** (boucle locale, réseau Docker 172.16/12). L'ancienne stratégie `framework` faisait confiance à n'importe quel client.
- nginx **écrase** `X-Forwarded-For` avec `$remote_addr` au lieu de le compléter.
- Le port 8080 de l'API est publié sur **127.0.0.1 uniquement** (docker compose). Le téléphone, le portail et l'application mobile passent par nginx (`http://PUBLIC_HOST:3000/api`). Swagger reste accessible sur le PC.

## Conséquences

- L'opérateur se connecte en quelques secondes sur le portail, avec un pavé numérique à gros boutons.
- **Limites assumées pour le PFA** : les compteurs de limitation par IP et de verrouillage fantôme sont **en mémoire**. Ils sont perdus au redémarrage de l'API et propres à une **instance unique** : avec plusieurs instances derrière un répartiteur, chaque instance aurait son propre budget. Pour un déploiement multi-instances, il faudrait les déplacer dans une table PostgreSQL ou un cache partagé (Redis). Le verrouillage des vrais comptes, lui, est en base et survit au redémarrage.
- Une PME dont tous les téléphones sortent par la même adresse (NAT) partage le budget de 20 échecs par 10 minutes. C'est acceptable sur un réseau local, où chaque téléphone a sa propre adresse.
- **Docker Desktop (Windows, macOS)** : les connexions entrantes sur un port publié arrivent à nginx avec l'adresse de la passerelle Docker (par exemple `172.24.0.1`), pas celle du téléphone. Constaté lors du test de bout en bout du 2026-12-04 : la limitation fonctionne (429 au 21e échec, un `X-Forwarded-For` falsifié est ignoré), mais **tous les clients du Wi-Fi partagent alors un seul budget**, et l'audit enregistre la passerelle. Pour la démo, c'est sans gravité : au pire, 20 PIN faux en 10 minutes bloquent le portail pendant quelques minutes. Sur un hôte Linux, Docker conserve l'adresse source et chaque téléphone a son propre budget : c'est la cible d'un vrai déploiement.
- Le portail est servi par le même domaine que le back-office : se connecter par PIN dans un navigateur remplace la session par mot de passe de ce navigateur.
