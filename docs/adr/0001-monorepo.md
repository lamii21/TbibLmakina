# ADR 0001 — Monorepo

- **Statut** : Acceptée
- **Date** : 2026-11-29

## Contexte

TbibLmakina comporte cinq briques (API Spring Boot, back-office React, application
Flutter, service IA FastAPI, simulateur IoT) développées par une équipe de deux
personnes sur 14 semaines. Les contrats entre briques (API REST, synchronisation
hors ligne, topics MQTT) évoluent souvent pendant le projet.

## Décision

Un seul dépôt Git, un dossier par brique (`api/`, `web/`, `mobile/`, `ai/`,
`simulator/`), une documentation commune (`docs/`) et un `docker-compose.yml`
racine qui démarre l'ensemble (ENF-43). La CI GitHub Actions construit et teste
chaque brique dans un job séparé, déclenché seulement si ses fichiers changent.

## Conséquences

- Une modification de contrat (API + web + mobile) tient dans un seul commit / PR.
- Démarrage de la démo en une commande sur une machine vierge (critère d'acceptation « Déploiement »).
- Chaque brique garde son outillage natif (Maven, npm, pub, pip) : pas d'outil de build monorepo.
- Le dépôt grossit plus vite ; les artefacts de build restent exclus par `.gitignore`.
