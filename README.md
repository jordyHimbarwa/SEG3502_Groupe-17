# CAR-HMS — Système de gestion des randonnées du Club Cairn

Application complète (livrable 3) du système de gestion des événements de randonnée du Club de randonnée Cairn
(document d'exigences CAR-Req-01) : back-end Kotlin / Spring Boot en architecture propre, front-end Angular,
base PostgreSQL, sécurité par session, services externes réels (CCN, Open-Meteo, SMTP) et carte des sentiers.

Document du livrable : [docs/livrable-3.md](docs/livrable-3.md).

## Démarrage rapide (Docker Compose)

Prérequis : Docker avec Docker Compose v2.

```bash
docker compose up --build
```

| Service | Adresse | Rôle |
|---|---|---|
| Application (Angular + API) | http://localhost:8080 | Interface utilisateur ; nginx relaie `/api` vers le back-end |
| Courriels envoyés (Mailpit) | http://localhost:8025 | Boîte de réception de tous les courriels du système |

Le premier démarrage compile les deux images (quelques minutes). La base de données est ensuite amorcée :
copie locale des sentiers de la CCN, comptes de test, codes d'invitation et randonnées de démonstration
(datées par rapport au jour du démarrage). Pour repartir d'une base vide : `docker compose down -v`.

## Comptes de test

| Rôle | Courriel | Mot de passe | Remarques |
|---|---|---|---|
| Administrateur | `admin@cairn.ca` | `Admin2026!` | Randonneurs, toutes les randonnées, ordonnanceur, rapport |
| Organisateur de randonnée | `organisateur@cairn.ca` | `Orga2026!` | Certification de chef jusqu'à « très difficile » (expire en 2028) ; aussi randonneur expert |
| Randonneur | `randonneur@cairn.ca` | `Rando2026!` | Niveau intermédiaire |
| Randonneur | `debutant@cairn.ca` | `Rando2026!` | Niveau débutant |
| Randonneur | `expert@cairn.ca` | `Rando2026!` | Niveau expert |
| Randonneur suspendu | `suspendu@cairn.ca` | `Rando2026!` | Adhésion suspendue : la connexion réussit, l'inscription est refusée |

## Codes d'invitation (Enregistrer un randonneur)

`CAIRN-2026-0001`, `CAIRN-2026-0002`, `CAIRN-2026-0003`, `CAIRN-2026-0004`, `CAIRN-2026-0005`

Chaque code ne sert qu'une fois. Page : **Devenir membre** (`/adhesion`).

## Déclencher l'ordonnanceur sans attendre l'échéance

« Fermer une randonnée » et « Envoyer un rappel de randonnée » sont déclenchés par l'acteur Système
(`HikeScheduler`) : fermeture chaque nuit à 0 h 05, rappels chaque matin à 8 h (heure de l'Est).
Pour les tests, connectez-vous en **administrateur**, puis **Administration → Randonnées et tâches** :

- **Fermer les randonnées échues** : exécute immédiatement la tâche planifiée de fermeture ;
- **Envoyer les rappels de demain** : exécute immédiatement la tâche planifiée des rappels ;
- boutons **Fermer** et **Rappel** sur chaque ligne : déclenchent la commande pour une seule randonnée
  (le domaine refuse la fermeture si la date limite n'est pas atteinte, et le rappel si la randonnée n'a pas lieu demain).

Les données de démonstration contiennent la randonnée « Balade du lendemain » : elle a lieu demain, sa date limite
est aujourd'hui et elle a deux participants confirmés. Elle permet donc de démontrer les deux tâches.
Les courriels apparaissent dans Mailpit (http://localhost:8025).

Les horaires peuvent aussi être modifiés : `CLOSE_CRON="0 */2 * * * *" REMINDER_CRON="0 */2 * * * *" docker compose up -d backend`.

## Simuler l'indisponibilité d'un service externe

```bash
# Service météorologique injoignable : le rappel est envoyé, sans avertissement météo.
WEATHER_API_URL=http://meteo.invalide docker compose up -d --wait backend

# Données de la CCN injoignables : la création de randonnée utilise la copie locale des sentiers.
CCN_API_URL=http://ccn.invalide docker compose up -d --wait backend

# Service de courriel arrêté : les inscriptions et annulations sont tout de même enregistrées.
docker compose stop mailpit

# Retour à la normale
docker compose start mailpit && docker compose up -d --wait backend
```

## Compiler et exécuter sans Docker (développement)

Prérequis : JDK 21, Node.js 22 LTS, une base PostgreSQL et un serveur SMTP (par exemple les conteneurs
`db` et `mailpit` du fichier Compose, en publiant le port 5432).

```bash
# Contrats Cucumber (stubs en mémoire, aucune base requise)
./gradlew test

# Back-end sur http://localhost:8080 (variables : DB_URL, DB_USER, DB_PASSWORD, MAIL_HOST, MAIL_PORT…)
DB_URL=jdbc:postgresql://localhost:5432/carhms ./gradlew bootRun

# Front-end sur http://localhost:4200 (relaie /api vers le port 8080)
cd frontend && npm ci && npx ng serve
```

Le rapport Cucumber est produit dans `build/reports/cucumber/contracts.html`. Le workflow
`.github/workflows/contracts.yml` exécute les contrats ; il se déclenche manuellement depuis l'onglet Actions.

## Structure

```
src/main/kotlin/ca/cairn/hms/
├── domain/                 Modèle du domaine, un paquetage par sous-domaine (aucune dépendance vers l'infrastructure)
│   ├── hike, signup, hiker, trail, reporting, shared
├── application/
│   ├── usecases/           Une interface par cas d'utilisation (commandes) + implementation/
│   ├── services/           Ports des services externes : authentification, CCN, météo, courriel, codes d'invitation
│   └── dtos/               DTO de requête et de résultat
├── infrastructure/         Adaptateurs (dépendances inversées et injectées par Spring)
│   ├── web/                Contrôleurs REST : appellent uniquement les commandes de l'application
│   ├── persistence/        Entités JPA, dépôts et fabriques du domaine, chiffrement des données personnelles
│   ├── security/           Spring Security : session, CSRF, BCrypt, AuthenticationService
│   ├── ccn/                Couche anticorruption des données ouvertes de la CCN (API ArcGIS + instantané)
│   ├── weather/            Adaptateur Open-Meteo
│   ├── email/              Adaptateur SMTP
│   ├── invitation/         Codes d'invitation
│   ├── events/             Émetteur d'événements de domaine (journal + bus Spring)
│   ├── scheduling/         Ordonnanceur (Fermer une randonnée, Envoyer un rappel)
│   └── seed/               Amorçage : réplication des sentiers et données de démonstration
└── config/                 Horloge du système
src/test/                   Contrats Cucumber et stubs du livrable 2 (fabriques, dépôts, services)
frontend/                   Application Angular (pages, services, adaptateur de cartographie Leaflet)
docs/                       Documents des livrables, maquettes filaires et scénarimages
```

## Cas d'utilisation → interface → API

| Cas d'utilisation | Page | Point d'entrée REST | Commande |
|---|---|---|---|
| Parcourir les randonnées | Accueil `/`, détails `/randonnees/:id` | `GET /api/hikes`, `GET /api/hikes/{id}`, `GET /api/me/recommended-hikes` | `BrowseHikes` |
| Se connecter / Se déconnecter | `/connexion`, bouton « Se déconnecter » | `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/session` | `LogIn`, `LogOut` |
| Enregistrer un randonneur | `/adhesion` | `POST /api/hikers` | `RegisterHiker` |
| S'inscrire à une randonnée | Détails d'une randonnée | `POST /api/hikes/{id}/sign-ups` | `SignUpForHike` |
| Annuler une inscription | `/mes-inscriptions`, détails | `GET /api/me/sign-ups`, `DELETE /api/me/sign-ups/{id}` | `ViewMySignUps`, `CancelSignUp` |
| Mettre à jour un randonneur | `/profil`, Administration → Randonneurs | `PUT /api/me/profile`, `PUT /api/admin/hikers/{id}/…` | `UpdateHiker` |
| Créer une randonnée | `/organisateur/nouvelle` | `GET /api/me/trails`, `POST /api/hikes` | `CreateHike` |
| Annuler une randonnée | `/organisateur`, Administration | `GET /api/me/managed-hikes`, `POST /api/hikes/{id}/cancellation` | `CancelHike` |
| Fermer une randonnée | Ordonnanceur, Administration | `POST /api/admin/scheduler/close-due-hikes`, `POST /api/admin/hikes/{id}/close` | `CloseHike` |
| Envoyer un rappel | Ordonnanceur, Administration | `POST /api/admin/scheduler/send-due-reminders`, `POST /api/admin/hikes/{id}/send-reminder` | `SendHikeReminder` |
| Générer un rapport d'utilisation | Administration → Rapport | `GET /api/admin/trails`, `GET /api/admin/reports/trail-usage` | `GenerateTrailUsageReport` |

## Sources de données externes

- Sentiers : couche « Paths and Trails » publiée par la Commission de la capitale nationale (CCN), service ArcGIS ;
  un instantané du même jeu de données est inclus (`src/main/resources/ncc/`) pour la réplication initiale.
- Météo : [Open-Meteo](https://open-meteo.com/) (gratuit, sans clé).
- Fonds de carte : © contributeurs [OpenStreetMap](https://www.openstreetmap.org/copyright).
