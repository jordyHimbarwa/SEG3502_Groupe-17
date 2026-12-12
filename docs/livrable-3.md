<div align="center">

# Livrable 3 : Infrastructure et système complet

## CAR-HMS — Système de gestion d'événements de randonnée Cairn

**Équipe : Groupe 17**

SEG 3502 — Architecture et conception de logiciel · Automne 2026
Professeur : Kalonji Kalala
Date : 9 décembre 2026

| Membre | Nom d'utilisateur GitHub | Numéro d'étudiant |
|---|---|---|
| Jordy-Ardy Himbarwa | jordyHimbarwa | 300253195 |
| Mena Girgis | _À compléter_ | 300293273 |

</div>

---

## 1. Résumé

Ce document présente l'infrastructure qui complète CAR-HMS. Le système exécute maintenant chaque cas d'utilisation
de bout en bout, de l'interface Angular jusqu'à la base PostgreSQL. Il s'adresse au professeur et au correcteur du cours.
Il présente les hypothèses et les changements apportés au domaine et à la couche application, la justification
architecturale (attributs de qualité, concurrence et déploiement), la conception de l'expérience utilisateur,
la fonctionnalité bonus « Carte de randonnée » et la déclaration d'utilisation de l'IA générative.

## 2. Description de l'équipe et des rôles

| Membre | Tâches réalisées | Pourcentage | Heures |
|---|---|---|---|
| Jordy-Ardy Himbarwa | _À compléter_ | _%_ | _h_ |
| Mena Girgis | _À compléter_ | _%_ | _h_ |

> _À compléter par l'équipe : répartition réelle du travail et, s'il y a lieu, explication d'une répartition inégale._

## 3. Hypothèses

### 3.1 Hypothèses

1. **Sentiers de la CCN.** Les sentiers proviennent de la couche « Paths and Trails » publiée par la CCN
   (service ArcGIS, portefeuille « Parc de la Gatineau »). La CCN publie des *segments* : un sentier du domaine
   regroupe les segments de même nom français (ou, à défaut, de même numéro). Son identifiant est `CCN-<nom-normalisé>`.
2. **Difficulté d'un sentier.** La difficulté d'un sentier est celle de son segment le plus difficile.
   La CCN n'utilise pas le niveau « modéré » ; une difficulté inconnue est traitée comme « modérée ».
3. **Saison d'ouverture.** « Été » (CCN) correspond à la saison estivale du parc, du 1er mai au 30 novembre.
   « Hiver » va du 1er décembre au 31 mars, sinon le sentier est ouvert toute l'année. Si les segments diffèrent,
   la saison la plus restrictive est retenue.
4. **Randonnée permise.** La randonnée est permise sur un sentier si au moins un segment l'autorise et qu'aucun ne l'interdit.
5. **Point de départ.** Le point de départ d'un sentier est le premier point de son tracé. Il sert aux prévisions
   météo lorsqu'aucun point de rencontre n'est choisi.
6. **Comptes.** Un randonneur s'authentifie avec son courriel, qui reste son identifiant unique.
   Un administrateur possède un compte sans profil de randonneur. Le rôle d'organisateur découle de la présence
   d'une certification de chef ; il est recalculé à chaque requête, donc sans délai après l'enregistrement d'une certification.
7. **Connexion avec adhésion inactive.** La connexion réussit, mais l'inscription est refusée (variante 5a du livrable 1).
8. **Randonnées complètes.** Parcourir les randonnées ne montre que les randonnées *ouvertes*, comme l'exige le contrat.
   Une randonnée complète reste consultable par lien direct par un randonneur connecté, qui peut alors rejoindre la liste d'attente.
9. **Rapport d'utilisation.** Il compte toutes les randonnées dont la date se situe dans la période (bornes incluses),
   y compris les annulées. Les participants sont les inscriptions confirmées des randonnées non annulées.
10. **Ordonnanceur.** La fermeture s'exécute chaque nuit à 0 h 05 et les rappels chaque matin à 8 h (heure de l'Est).
    Un rappel déclenché deux fois le même jour est envoyé deux fois ; l'administrateur est responsable des déclenchements manuels.
11. **Mot de passe.** Il doit contenir au moins 8 caractères (validation de l'adaptateur Web).

### 3.2 Modifications du domaine et de la couche application

| Modification | Justification |
|---|---|
| `GeoPoint` (objet-valeur, `domain.shared`) | Le point de rencontre, le tracé d'un sentier et la météo exigent des coordonnées ; la distance (haversine) est une règle du domaine. |
| `Trail.startLocation` et `Trail.route` | Tracé publié par la CCN (bonus) ; le point de départ sert aux prévisions météo. |
| `Hike.meetingPoint`, paramètre `meetingPoint` de `HikeFactory`, `HikeFacade.createHike` et `CreateHikeQuery` | Fonctionnalité bonus ; nouvelle règle « point de rencontre trop éloigné du sentier » (plus de 5 km). |
| `WeatherService.forecast(GeoPoint, date)` (au lieu d'une chaîne) | Les services réels (Open-Meteo) prévoient la météo à des coordonnées, pas à un nom de lieu. |
| `TrailRepository.findAll`, `HikerRepository.findAll`, `SignUpRepository.findByHikerId` | Listes nécessaires à l'interface : sentiers proposés, randonneurs pour l'administrateur, inscriptions d'un randonneur. |
| Sous-domaine Rapports : `ReportingPeriod`, `TrailUsageReport`, `HikeUsage`, `ReportingFacade` | Nouveau cas d'utilisation Générer un rapport d'utilisation des sentiers (lecture seule). |
| `HikeFacade` : `findAllHikes`, `findHikesOrganizedBy`, `findHikesDueForClosing`, `findHikesStartingOn`, `findHikesOnTrail` | Requêtes de l'ordonnanceur, du rapport et de la gestion des randonnées. |
| Nouvelles commandes `LogIn`, `LogOut`, `GenerateTrailUsageReport`, `ViewMySignUps` | Cas d'utilisation exclus des livrables précédents ; consultation des inscriptions avant leur annulation. |
| Commandes ajoutées aux interfaces existantes : `BrowseHikes.getHikeDetails`, `CreateHike.listTrails`, `CancelHike.listManagedHikes`, `UpdateHiker.getHikerProfile` / `listHikers`, `CloseHike.closeDueHikes`, `SendHikeReminder.sendDueReminders` | Les contrôleurs n'accèdent jamais aux façades ni aux dépôts : chaque donnée affichée passe par une commande qui vérifie l'autorisation. L'ordonnanceur appelle des commandes plutôt que de parcourir lui-même les dépôts. |
| `AuthenticationService` : `logIn`, `logOut`, `emailOf` ; `CcnTrailService.listTrails` | Ports des services externes requis par les nouvelles commandes. |
| DTO : `HikeDetailsDto`, `TrailDto`, `SessionDto`, `MySignUpDto`, `HikerProfileDto`, `TrailUsageReportDto`, `CoordinatesDto` ; champs ajoutés à `HikeSummaryDto` (capacité, liste d'attente, point de rencontre) | Données affichées par les vues. |
| `@Transactional` sur les implémentations des commandes | Chaque commande est atomique (ex. : annuler une randonnée et toutes ses inscriptions). Sans gestionnaire de transactions, comme dans les contrats, l'annotation est sans effet. |
| `DtoAssembler` | La traduction agrégat → DTO était dupliquée dans plusieurs commandes. |

**Contrats.** Les stubs du livrable 2 restent dans `src/test` et implémentent les nouvelles méthodes.
`create_hike.feature` contient deux nouveaux scénarios (bonus) et `generate_trail_usage_report.feature` est un nouveau contrat.
Les 14 fichiers de contrats (51 scénarios, 75 cas en comptant les exemples des plans de scénario) réussissent avec `./gradlew test`.

## 4. Justification architecturale

### 4.1 Architecture propre

```mermaid
flowchart LR
  subgraph Infrastructure
    WEB[web : contrôleurs REST]
    SCHED[scheduling : ordonnanceur]
    SEC[security : Spring Security]
    PERS[persistence : JPA / PostgreSQL]
    EXT[ccn, weather, email, invitation, events]
  end
  subgraph Application
    UC[usecases : commandes]
    PORTS[services : ports]
  end
  subgraph Domaine
    FAC[façades]
    AGG[agrégats, objets-valeurs, événements]
    REPO[interfaces de dépôts et de fabriques]
  end
  WEB --> UC
  SCHED --> UC
  UC --> FAC
  UC --> PORTS
  FAC --> AGG
  FAC --> REPO
  SEC -. implémente .-> PORTS
  EXT -. implémente .-> PORTS
  PERS -. implémente .-> REPO
```

- **La structure du code suit la conception.** `domain` contient un paquetage par sous-domaine, `application` contient
  une interface par cas d'utilisation, et `infrastructure` un paquetage par type d'adaptateur.
- **Indépendance.** `domain` et `application` n'importent aucune classe de `infrastructure`, ni JPA, ni HTTP.
  Le modèle de persistance (`infrastructure.persistence.Entities`) est distinct du modèle du domaine ;
  `Mappers` traduit l'un vers l'autre.
- **Inversion et injection des dépendances.** Le domaine déclare `HikeRepository`, `HikeFactory`, `DomainEventEmitter`, etc.,
  et la couche application déclare `WeatherService`, `EmailService`, etc. Spring injecte les adaptateurs de l'infrastructure
  à l'exécution, et les stubs du livrable 2 dans les contrats (le contexte des contrats ne balaie pas `infrastructure`).
- **Adaptateurs Web.** Les contrôleurs (`infrastructure.web.Controllers`) ne font que traduire HTTP en requêtes DTO
  et appeler une commande. L'identifiant de l'acteur vient toujours de la session, jamais du corps de la requête.

### 4.2 Attributs de qualité

| Attribut (CAR-Req-01) | Mécanisme de l'architecture |
|---|---|
| **Authentification** | Spring Security, session côté serveur : cookie `CAIRN_SESSION` HttpOnly, SameSite=Lax, expiration après 30 min. L'identifiant de session est renouvelé à la connexion (fixation de session). Les mots de passe sont hachés avec BCrypt (facteur 12). L'échec de connexion renvoie un message générique (« identifiants invalides »). La déconnexion invalide la session côté serveur. |
| **Autorisation** | Deux niveaux. (1) Filtre HTTP : seuls `GET /api/hikes…`, la connexion et l'enregistrement sont publics ; `/api/admin/**` exige `ROLE_ADMIN` ; le reste exige une session. (2) Chaque commande vérifie le rôle et la propriété : organisateur certifié, propriétaire de l'inscription, organisateur de la randonnée ou administrateur. L'adaptateur `AuthenticationService.isAuthenticated(id)` compare l'identifiant à celui de la session HTTP : une commande ne peut pas agir au nom d'un autre utilisateur. Côté Angular, des gardes de route masquent les pages non permises (ergonomie seulement). |
| **Protection CSRF** | Jeton dans le cookie `XSRF-TOKEN`, renvoyé par Angular dans l'en-tête `X-XSRF-TOKEN` pour toute requête qui modifie l'état. |
| **Confidentialité des informations des randonneurs** | Les informations personnelles (nom, téléphone, adresse, date de naissance, personne-ressource, tuteur légal) sont chiffrées dans la base avec AES-256-GCM (`EncryptedStringConverter`) ; la clé vient d'une variable d'environnement, jamais de la base. Un randonneur ne consulte que son propre profil ; seul l'administrateur voit la liste. Les listes publiques n'exposent que le nom de l'organisateur. La base n'a aucun port publié (réseau Docker interne). Les journaux n'incluent ni destinataires ni données personnelles. Les erreurs n'exposent jamais de trace technique. |
| **Indisponibilité des services externes** | Chaque adaptateur fixe un délai (3 à 8 s) et traduit toute erreur en exception de port. **Météo** : le rappel est envoyé sans avertissement. **CCN** : `CreateHike` utilise la copie locale des sentiers ; l'amorçage réplique la CCN ou, à défaut, l'instantané inclus. **Courriel** : l'échec est journalisé ; l'inscription ou l'annulation reste enregistrée. La sonde de santé exclut le serveur de courriel. |
| **Traçabilité des changements d'état** | Chaque étape du cycle de vie est consignée dans l'agrégat (`StatusChange` : acteur, date). Chaque événement de domaine est inscrit dans `domain_event_log`, dans la même transaction, puis publié sur le bus Spring. |
| **Intégrité (inscriptions concurrentes)** | Dans une transaction d'écriture, `JpaHikeRepository.findById` verrouille la randonnée (`SELECT … FOR UPDATE`). Deux inscriptions simultanées à la dernière place sont donc sérialisées : la capacité ne peut pas être dépassée. |

### 4.3 Concurrence et déploiement

**Style : application monopage (client riche).** Le navigateur charge une seule fois l'application Angular,
qui appelle une API REST JSON. Ce choix est justifié par :

- **Les exigences techniques** : Angular et TypeScript côté client, Spring Boot côté serveur.
- **La séparation des responsabilités** : le client gère la présentation et la navigation ; le serveur gère les règles
  et la sécurité. Aucune règle métier ne vit dans le client, qui ne fait que les afficher.
- **L'expérience utilisateur** : la recherche multicritère, le filtre « à mon niveau » et la carte interactive
  réagissent sans rechargement de page.
- **Un serveur sans état de présentation** : chaque requête est traitée par un fil de Tomcat dans sa propre transaction.
  L'ordonnanceur s'exécute dans un fil distinct et appelle les mêmes commandes. Le seul état partagé est la base,
  protégée par les transactions et le verrou pessimiste décrit plus haut.
- **Une même origine** : nginx sert les fichiers d'Angular et relaie `/api` vers le back-end. Les cookies
  de session et CSRF restent sur la même origine (pas de CORS).

**Diagramme de déploiement (Docker Compose).**

```mermaid
flowchart LR
  user([Navigateur<br/>Angular SPA])
  subgraph host[Hôte Docker]
    subgraph web[réseau « web »]
      fe["frontend<br/>nginx 1.27<br/>:80 → hôte :8080"]
    end
    subgraph data[réseau « data »]
      be["backend<br/>Spring Boot 3.5 / JRE 21<br/>:8080"]
      db[("db<br/>PostgreSQL 17<br/>volume db-data")]
      mail["mailpit<br/>SMTP :1025<br/>Web :8025 → hôte"]
    end
  end
  osm[(Tuiles OpenStreetMap)]
  meteo[(API Open-Meteo)]
  ccn[(CCN — ArcGIS<br/>Paths and Trails)]
  user -- "HTTP : fichiers statiques et /api (JSON)" --> fe
  user -- "HTTPS : tuiles de carte" --> osm
  fe -- "HTTP /api → backend:8080" --> be
  be -- "JDBC :5432" --> db
  be -- "SMTP :1025" --> mail
  be -- "HTTPS (délai 3 s)" --> meteo
  be -- "HTTPS (délai 8 s)" --> ccn
```

Le back-end est sur les deux réseaux. La base et Mailpit ne sont joignables que depuis le réseau `data`.
Le back-end n'est démarré qu'une fois la base saine. Le front-end n'est démarré qu'une fois le back-end *prêt*
(sonde `/actuator/health/readiness`, qui passe à UP après l'amorçage des données).

## 5. Conception de l'expérience utilisateur

Le gabarit visuel fourni (page d'accueil d'un site de billetterie) a été adapté au club. On en retrouve
la navigation en majuscules, le bouton en pilule à dégradé rose et violet, le grand titre dont un mot est en vert,
la carte de recherche en dégradé bleu et violet avec des pastilles de catégories (ici, les difficultés)
et les cartes de résultats. L'illustration (montagnes, logo en cairn) est propre au club.

### 5.1 Maquettes filaires

![Maquette filaire — accueil](images/wireframes/accueil.svg)

![Maquette filaire — détails d'une randonnée](images/wireframes/details.svg)

![Maquette filaire — créer une randonnée](images/wireframes/creer-randonnee.svg)

**Flux des vues.**

```mermaid
flowchart LR
  A[Accueil<br/>Parcourir] --> D[Détails d'une randonnée]
  A --> L[Connexion]
  A --> R[Devenir membre]
  R --> L
  L --> A
  D -- visiteur --> L
  D --> MI[Mes inscriptions]
  A --> P[Profil]
  A --> O[Mes randonnées<br/>organisateur]
  O --> C[Créer une randonnée]
  C --> D
  A --> ADM[Administration<br/>randonneurs · tâches · rapport]
  ADM --> D
```

### 5.2 Scénarimages

Les images sont des captures de l'application réelle, exécutée avec Docker Compose.

#### Se connecter

| 1. Le visiteur clique sur « Se connecter » | 2. Identifiants invalides : message générique | 3. Saisie correcte | 4. Session ouverte : menu selon le rôle |
|---|---|---|---|
| ![](images/storyboards/login-1-accueil-visiteur.jpg) | ![](images/storyboards/login-2-identifiants-invalides.jpg) | ![](images/storyboards/login-3-formulaire.jpg) | ![](images/storyboards/login-4-session-ouverte.jpg) |

#### Se déconnecter

| 1. L'utilisateur connecté clique sur « Se déconnecter » | 2. Session fermée : liste publique des randonnées ouvertes |
|---|---|
| ![](images/storyboards/logout-1-menu.jpg) | ![](images/storyboards/logout-2-visiteur.jpg) |

#### Créer une randonnée

| 1. « Mes randonnées » → « Créer une randonnée » | 2. Choix du sentier, saisie et point de rencontre sur la carte | 3. Randonnée créée, à l'état « ouverte » | 4. Visible dans la liste publique |
|---|---|---|---|
| ![](images/storyboards/create-1-mes-randonnees.jpg) | ![](images/storyboards/create-2-formulaire-carte.jpg) | ![](images/storyboards/create-3-randonnee-creee.jpg) | ![](images/storyboards/create-4-visible-dans-la-liste.jpg) |

#### S'inscrire à une randonnée

| 1. Le randonneur choisit une randonnée | 2. Détails, places et carte | 3. Inscription confirmée et courriel envoyé | 4. L'inscription figure dans « Mes inscriptions » |
|---|---|---|---|
| ![](images/storyboards/signup-1-liste.jpg) | ![](images/storyboards/signup-2-details.jpg) | ![](images/storyboards/signup-3-confirmee.jpg) | ![](images/storyboards/signup-4-mes-inscriptions.jpg) |

## 6. Déclaration relative à l'IA générative

**Outil :** Claude Code (extension VS Code), modèle Claude Opus 5.5 d'Anthropic (`claude-opus-5-5`), novembre 2026.

**Parties concernées et tâches demandées :** à partir des livrables 1 et 2, de l'énoncé du livrable 3 et d'un gabarit
visuel fourni par l'équipe, l'outil a produit :

- l'infrastructure du back-end (`infrastructure.*`) : persistance JPA et chiffrement, sécurité, contrôleurs REST,
  adaptateurs CCN, Open-Meteo et SMTP, ordonnanceur, amorçage des données ;
- les ajouts au domaine et à la couche application énumérés à la section 3.2, et les contrats Cucumber associés ;
- l'application Angular (`frontend/`) et sa mise en forme d'après le gabarit, dont l'adaptateur de cartographie ;
- `Dockerfile`, `docker-compose.yml`, la configuration nginx et le `README.md` ;
- les maquettes filaires (SVG), les scénarimages (captures automatisées avec Playwright) et une première version
  des sections 3 à 5 et 7 de ce document.

**Méthode de vérification :**

- `./gradlew test` : les 14 contrats (51 scénarios, 75 cas avec les exemples) réussissent ;
- tests de l'API avec `curl` : CSRF obligatoire, refus 401/403 selon le rôle, chiffrement vérifié directement
  dans PostgreSQL, rapport et ordonnanceur ;
- parcours de bout en bout dans un navigateur (Playwright) contre `docker compose up` : connexion, refus pour niveau
  insuffisant, inscription confirmée, liste d'attente, création d'une randonnée avec point de rencontre,
  administration et rapport ;
- pannes simulées : météo (`WEATHER_API_URL` invalide : rappels envoyés sans avertissement), CCN (`CCN_API_URL`
  invalide : création à partir de la copie locale) et courriel (Mailpit arrêté : inscription enregistrée) ;
- _à compléter par l'équipe : relecture du code et du document, et vérification de leur conformité avec les livrables 1 et 2._

## 7. Démonstration

Vidéo de démonstration : https://app.screencastify.com/watch/nTTT2OTBKZyfkWGOGVbj

Plan suggéré (environ 10 minutes) :

1. `docker compose up --build`, puis l'accueil en tant que visiteur : recherche par nom, date et difficulté.
2. Devenir membre avec `CAIRN-2026-0001` ; refus d'un mineur sans tuteur légal.
3. Se connecter (`randonneur@cairn.ca`) : échec, puis succès ; filtre « À mon niveau ».
4. S'inscrire (confirmée), refus pour niveau insuffisant, courriel dans Mailpit ; liste d'attente sur « Petit groupe complet ».
5. Annuler une inscription confirmée : promotion du premier en attente et courriel.
6. Mettre à jour son profil ; Se déconnecter.
7. Organisateur : Créer une randonnée en choisissant le point de rencontre sur la carte (bonus) ; Annuler une randonnée avec un motif.
8. Administrateur : changer un statut d'adhésion, enregistrer une certification, Fermer les randonnées échues,
   Envoyer les rappels de demain, Générer le rapport d'utilisation.
9. Météo injoignable : `WEATHER_API_URL=http://meteo.invalide docker compose up -d --wait backend`, renvoyer le rappel
   et montrer qu'il arrive sans avertissement.
10. Parcourir les randonnées : tracé du sentier et point de rencontre sur la carte (bonus).

## 8. Fonctionnalité bonus : Carte de randonnée

| Modification | Justification |
|---|---|
| Objet-valeur `GeoPoint` (`domain.shared`), avec validation des coordonnées et distance haversine | Concept du domaine partagé par les sentiers et les randonnées. |
| `Hike.meetingPoint` ; paramètre de `Hike.open`, `HikeFactory.createHike` et `HikeFacade.createHike` | Le point de rencontre fait partie de la randonnée et est fixé à sa création. |
| Règle `point de rencontre trop éloigné du sentier` (plus de 5 km du tracé) | Éviter un point de rencontre aberrant (clic par erreur loin du parc). |
| `Trail.route` (segments de points) et `Trail.startLocation` | Le tracé publié par la CCN est une donnée du sentier ; la couche anticorruption (`NccTrailTranslator`) convertit le GeoJSON [longitude, latitude] de la CCN. |
| `CreateHikeQuery.meetingPoint` (`CoordinatesDto`), `HikeSummaryDto.meetingPoint`, `HikeDetailsDto.trail.route` | La couche application transmet le point choisi et expose le tracé aux vues. |
| Contrat `createHike` : scénarios « Création avec un point de rencontre choisi sur la carte » et « Point de rencontre trop éloigné du sentier » | Le contrat est mis à jour, comme le demande l'énoncé. |
| Persistance : colonnes `meeting_latitude` / `meeting_longitude` et tracé du sentier en JSON | Sans effet sur le domaine. |
| Port `MapProvider` / `MapView` (Angular) et adaptateur `LeafletMapProvider` (Leaflet + tuiles OpenStreetMap), choisi dans `app.config.ts` | Le service de cartographie est hors du domaine et de la couche application. `TrailMapComponent` ne connaît que le port : changer de fournisseur de cartes ne modifie que l'adaptateur et la ligne d'injection. |
| Pages : carte sur les détails (tracé, accès au sentier, point de rencontre) et carte cliquable sur « Créer une randonnée » | Réponses aux trois besoins du club : voir l'itinéraire, choisir le point de rencontre, le retrouver. |
| Le rappel de la veille indique le point de rencontre, et la météo est prévue à ce point | Cohérence : le groupe se réunit au point de rencontre. |

## 9. Références

- CAR-Req-01, *Document des exigences initiales du système CAR-HMS*.
- SEG 3502, *Livrable 1 : domaine initial* et *Livrable 2 : Domaine*, Groupe 17, automne 2026.
- SEG 3502, *Livrable 3 : Infrastructure et système complet*, énoncé, automne 2026.
- Commission de la capitale nationale, couche *Paths and Trails* (ArcGIS FeatureServer `NCC_Paths_and_Trails`), https://services2.arcgis.com/WLyMuW006nKOfa5Z/ArcGIS/rest/services/NCC_Paths_and_Trails/FeatureServer
- Open-Meteo, *Weather Forecast API*, https://open-meteo.com/en/docs
- OpenStreetMap, *Copyright and License*, https://www.openstreetmap.org/copyright ; Leaflet, https://leafletjs.com/
- Spring, *Spring Security Reference — CSRF for Single-Page Applications*, https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
- Angular, *HttpClient — XSRF protection*, https://angular.dev/best-practices/security
- Mailpit, https://mailpit.axllent.org/
- LLM Guidelines, *Declare usage*, https://llm-guidelines.org/guidelines/declare-usage/
- Dépôt GitHub du projet : https://github.com/jordyHimbarwa/SEG3502_Groupe-17
