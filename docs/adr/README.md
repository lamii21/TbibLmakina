# Décisions d'architecture (ADR)

Chaque décision structurante est consignée dans un fichier `NNNN-titre.md`
(format : Contexte, Décision, Conséquences). Une ADR acceptée n'est jamais
modifiée : on la remplace par une nouvelle ADR qui la marque « Remplacée ».

| N°   | Titre                                         | Statut   |
|------|-----------------------------------------------|----------|
| 0001 | [Monorepo](0001-monorepo.md)                  | Acceptée |
| 0002 | [Identifiants UUID v7](0002-uuid-v7.md)       | Acceptée |
| 0003 | [Suppression logique](0003-soft-delete.md)    | Acceptée |
| 0004 | [Sorties de stock : technicien et magasinier](0004-sorties-de-stock.md) | Acceptée |
| 0005 | [Relevés de compteur : technicien, responsable, admin](0005-releves-de-compteur.md) | Acceptée |
| 0006 | [Fichiers MinIO, contenu des QR codes et PUBLIC_HOST](0006-fichiers-qr-et-adresse-publique.md) | Acceptée |
| 0007 | [Politique de versions et Dependabot](0007-politique-de-versions-dependabot.md) | Acceptée |
| 0008 | [Connexion des opérateurs par matricule et PIN](0008-connexion-operateur-par-pin.md) | Acceptée |
| 0009 | [Cycle de vie des OT, temps d'arrêt et consignation](0009-cycle-de-vie-ot-temps-arret-consignation.md) | Acceptée |
| 0010 | [Génération des OT préventifs et acteur « système »](0010-generation-preventive-et-acteur-systeme.md) | Acceptée |
| 0011 | [Alertes de seuil : un signalement émis par la machine](0011-alertes-de-seuil.md) | Acceptée |
| 0012 | [Télémétrie MQTT : contrat, agrégation à la minute et rétention](0012-telemetrie-mqtt.md) | Acceptée |
| 0013 | [Stock : journal des mouvements, PMP, réservations et historique de référence](0013-stock-journal-pmp-reservations.md) | Acceptée |
| 0014 | [Application mobile du technicien : base locale, file d'opérations et synchronisation simple](0014-application-mobile-hors-ligne.md) | Acceptée |
| 0015 | [Synchronisation incrémentale et résolution des conflits](0015-synchronisation-incrementale-et-conflits.md) | Acceptée |
