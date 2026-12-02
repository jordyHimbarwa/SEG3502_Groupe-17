# language: fr
Fonctionnalité: GenerateTrailUsageReport.generateTrailUsageReport
  Afin de suivre l'utilisation des sentiers de la CCN par le club
  En tant qu'administrateur
  Je veux générer un rapport d'utilisation d'un sentier sur une période

  Contexte:
    Étant donné les randonnées suivantes sur le sentier "Sentier Wolf" :
      | titre        | date       | statut  | confirmées |
      | Wolf matin   | 2026-09-05 | fermée  | 4          |
      | Wolf soir    | 2026-09-12 | annulée | 2          |
      | Wolf automne | 2026-10-20 | ouverte | 2          |
      | Wolf hiver   | 2026-12-15 | ouverte | 3          |
    Et un administrateur connecté

  Scénario: Rapport sur une période
    Quand l'administrateur génère le rapport du sentier "Sentier Wolf" du "2026-09-01" au "2026-10-31"
    Alors le rapport compte 3 randonnées, 6 participants et 1 randonnée annulée
    Et aucune donnée n'est modifiée

  Scénario: Aucune randonnée sur la période
    Quand l'administrateur génère le rapport du sentier "Sentier Wolf" du "2027-01-01" au "2027-01-31"
    Alors le rapport compte 0 randonnées, 0 participants et 0 randonnée annulée

  Scénario: Période invalide
    Quand l'administrateur génère le rapport du sentier "Sentier Wolf" du "2026-10-31" au "2026-09-01"
    Alors la génération est refusée avec le motif "période invalide"

  Scénario: Un randonneur ne peut pas générer de rapport
    Étant donné un randonneur connecté "ana@exemple.ca"
    Quand "ana@exemple.ca" génère le rapport du sentier "Sentier Wolf" du "2026-09-01" au "2026-10-31"
    Alors la génération est refusée pour défaut d'autorisation
