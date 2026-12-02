# Sous-domaine : Rapports (`domain.reporting`)

**Type :** support

Rapports produits par les administrateurs.

- **Rapport d'utilisation d'un sentier :** pour un sentier et une période (début, fin), nombre de randonnées, nombre de participants et nombre de randonnées annulées.
- **Concepts :** `ReportingPeriod` (objet-valeur ; « période invalide » si le début suit la fin), `HikeUsage`, `TrailUsageReport` (objets-valeurs).
- **Règles :** les participants sont les inscriptions confirmées des randonnées non annulées ; le système ne suit pas la présence le jour même.
- **Conception :** lecture seule sur les données de `hike` et de `signup`, fournies par la commande ; `ReportingFacade` calcule le rapport sans modifier d'agrégat ni émettre d'événement.
- **Cas d'utilisation :** Générer un rapport d'utilisation des sentiers (`GenerateTrailUsageReport`).
