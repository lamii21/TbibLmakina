# ADR 0006 — Fichiers MinIO, contenu des QR codes et adresse publique (PUBLIC_HOST)

- **Statut** : Acceptée
- **Date** : 2026-12-01
- **Exigences** : EF-03, EF-04, EF-10, ENF-20

## Contexte

La phase 2 introduit deux éléments que l'on ouvre depuis un autre appareil que le PC qui héberge la stack :

1. les **documents** d'équipement (notices PDF, schémas, photos), stockés dans MinIO ;
2. les **étiquettes QR**, imprimées puis scannées au pied de la machine par un téléphone.

Pour la démonstration, la stack tourne sur un PC portable, et le téléphone est sur le même Wi-Fi. Une URL en `localhost` ne fonctionne pas depuis le téléphone, car `localhost` y désigne le téléphone lui-même. Le PC change aussi d'adresse IP d'un réseau à l'autre (maison, EMSI, salle de soutenance).

## Décision

### Stockage des fichiers

- Les fichiers sont envoyés **à l'API** en multipart. L'API vérifie le type réel (octets magiques : PDF, PNG, JPEG, WebP), limite la taille à 20 Mo, calcule le SHA-256, puis dépose l'objet dans MinIO sous la clé `equipment/<id équipement>/<id pièce jointe>.<ext>`.
- La lecture passe par une **URL signée** S3 valable 10 minutes, demandée à l'API (`GET .../documents/{id}/url`). Le bucket reste privé.
- La signature S3 couvre le nom d'hôte. L'API utilise donc deux adresses :
  - `MINIO_ENDPOINT` (`http://minio:9000`, réseau Docker) pour déposer les objets ;
  - `MINIO_PUBLIC_ENDPOINT` uniquement pour **signer** les URL remises au client.
- L'interface `FileStorage` isole MinIO : les tests d'intégration utilisent un stockage en mémoire.

### Contenu des QR codes

- Le QR code contient `PORTAL_BASE_URL/q/<qr_token>`.
- `qr_token` est un jeton aléatoire de 128 bits (Base64 URL, 22 caractères), généré par le serveur et jamais modifiable par le client. Il ne révèle ni l'UUID interne ni le code de l'équipement, et une étiquette compromise pourra être invalidée en régénérant le jeton.
- `GET /api/equipment/by-qr/{token}` retrouve l'équipement. La route web `/q/:token` redirige vers sa fiche ; en phase 3, elle ouvrira le portail opérateur (EF-10).
- Le `qr_token` est exposé dans `EquipmentResponse`. L'application mobile le recevra dans les données synchronisées pour retrouver l'équipement scanné **hors ligne** (phases 6-7).
- Les étiquettes suivent le gabarit **Avery L7160** (A4, 3 × 7 = 21 étiquettes de 63,5 × 38,1 mm). Une position de départ permet de réutiliser une planche entamée, y compris pour une étiquette unique.

### Adresse publique

- Une seule variable, **`PUBLIC_HOST`** (dans `.env`), donne l'adresse du PC vue du réseau. Docker compose en déduit `PORTAL_BASE_URL=http://PUBLIC_HOST:WEB_PORT` et `MINIO_PUBLIC_ENDPOINT=http://PUBLIC_HOST:MINIO_API_PORT`.
- Les scripts `scripts/detect-ip.ps1` (Windows) et `scripts/detect-ip.sh` (Linux, macOS, Git Bash, WSL) détectent l'IPv4 de l'interface qui porte la route par défaut. Ils ignorent les cartes virtuelles (WSL, Hyper-V, VMware, VirtualBox) et mettent `PUBLIC_HOST` à jour dans `.env`.
- Les ports du web (3000) et de MinIO (9000) sont publiés sur toutes les interfaces : `HÔTE:CONTENEUR` sans adresse, soit 0.0.0.0. Ils ne doivent pas être restreints à 127.0.0.1.

## Conséquences

- Après un changement de réseau : lancer `detect-ip`, puis `docker compose up -d` pour recréer l'API, puis **réimprimer les étiquettes**, car les anciennes pointent vers l'ancienne adresse. La fiche web affiche un avertissement si le QR code pointe vers `localhost`.
- Le pare-feu du PC doit autoriser les ports 3000 et 9000 sur le réseau privé.
- En HTTP sur une IP de réseau local, le navigateur du téléphone refuse le cookie `Secure` du refresh token. La connexion fonctionne, mais un rechargement de page redemande la connexion. Pour une démonstration, `DEMO_ALLOW_HTTP_COOKIE=true` retire l'attribut Secure :
  - la variable est désactivée par défaut et n'est lue que par `application-demo.yml` ;
  - `InsecureCookieGuard` empêche l'API de démarrer si elle est activée hors du profil `demo` ;
  - un vrai déploiement se fait en HTTPS, avec un cookie Secure.
- Un objet envoyé à MinIO dont l'enregistrement en base échoue reste orphelin. Ce cas est rare et sans risque (bucket privé) ; un nettoyage périodique est possible plus tard.
- En production, `PUBLIC_HOST` sera un nom de domaine servi en HTTPS ; les URL signées et les QR codes suivront sans changement de code.
