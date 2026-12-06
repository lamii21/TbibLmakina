# ADR 0007 — Politique de versions et Dependabot

- **Statut** : Acceptée
- **Date** : 2026-12-02
- **Exigences** : ENF sécurité (§7.3), maintenabilité (§7.5)

## Contexte

[docs/CONTRIBUTING.md](../CONTRIBUTING.md) fixe des **versions de référence** communes à l'équipe et à la CI : Java 21, Node 22, Python 3.11, Flutter, PostgreSQL 16, Testcontainers, etc. Une version ne change que volontairement, dans une PR dédiée qui met à jour ce tableau.

À sa première exécution, Dependabot (configuration par défaut) a ouvert trois PR contraires à cette règle :

- #4 : Java 21 → 24 (`eclipse-temurin`) ;
- #5 : Node 22 → 25 ;
- #3 : nginx 1.30 → 1.31, alors que 1.31 est une branche *mainline* et non stable.

Elles ont été fermées sans fusion. Il faut cependant garder les dépendances et les images à jour (correctifs de sécurité, base tz) sans être noyé de PR.

## Décision

Dependabot reste actif, avec la configuration `.github/dependabot.yml` suivante :

- **Écosystèmes suivis** :
  - Maven (`/api`) ;
  - npm (`/web`) ;
  - Docker (`/api`, `/web`) ;
  - GitHub Actions (`/`).
- **Majeures ignorées** (`version-update:semver-major`) dans tous les écosystèmes. Une montée majeure (Java, Node, Spring Boot, React...) se fait à la main, dans une PR dédiée qui met à jour le tableau des versions de docs/CONTRIBUTING.md.
- **Mineures et correctifs regroupés** : une seule PR par écosystème et par dossier, pour que la CI valide l'ensemble en une fois.
- **Fréquence mensuelle**.
- **nginx** : les montées mineures sont aussi ignorées. Seules les branches stables (mineure paire, ex. 1.30) sont utilisées, et le passage à la stable suivante se décide à la main.
- **Sécurité** : les alertes de vulnérabilité et les correctifs de sécurité automatiques (*Dependabot security updates*) sont **activés dans les réglages du dépôt**. Ils étaient désactivés et ont été activés le 2026-12-02.

Les images Docker sont en outre reconstruites avec `docker compose build --pull`, car les tags de version (`21-jre`, `1.30-alpine`, `22-alpine`) sont republiés par leurs éditeurs avec les correctifs système et la tzdata récente.

## Conséquences

- Au plus quelques PR par mois (une par écosystème et par dossier), testées par la CI avant fusion.
- Les règles `ignore` s'appliquent aussi aux correctifs de sécurité. Une vulnérabilité corrigée **uniquement** dans une version majeure donne une alerte, mais pas de PR automatique : la montée de version se fait alors à la main, en priorité.
- Les briques Python (`ai/`, `simulator/`) et Flutter (`mobile/`) ne sont pas encore suivies. On les ajoutera quand leurs dépendances seront stabilisées, avec les mêmes règles.
