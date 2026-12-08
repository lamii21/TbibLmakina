# Firebase (notifications push, facultatif)

Les notifications push de l'application mobile (EF-45, ADR 0014) passent par Firebase Cloud Messaging.
**Sans Firebase, toute la GMAO fonctionne** : l'API n'envoie simplement aucun push et le mobile garde la
synchronisation et la cloche.

Pour les activer :

1. Créer un projet Firebase, y ajouter une application Android `ma.emsi.tbiblmakina`.
2. Console Firebase → Paramètres du projet → Comptes de service → « Générer une nouvelle clé privée ».
   Enregistrer le fichier ici sous le nom `service-account.json` (il est ignoré par git : c'est un secret).
3. Dans `.env` : `FIREBASE_CREDENTIALS_FILE=/run/secrets/firebase/service-account.json`, puis
   `docker compose up -d api`. Le journal de l'API affiche « Push notifications enabled ».
4. Côté mobile, passer les options Firebase au build (`--dart-define=FIREBASE_*`, voir `mobile/README.md`).
