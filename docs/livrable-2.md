# Livrable 2 : Domaine

## CAR-HMS — Système de gestion d’événements de randonnée Cairn

**Équipe : Groupe 17**  
**Produit / projet :** CAR-HMS (Cairn Hike Management System)  
**Cours :** SEG 3502 — Architecture et conception de logiciel, Université d’Ottawa, automne 2026  
**Professeur :** Kalonji Kalala  
**Livrable :** numéro 2 (Domaine)  
**Date :** 4 décembre 2026  
**Dépôt :** <https://github.com/jordyHimbarwa/SEG3502_Groupe-17>

| Membre | Identifiant GitHub | Numéro d’étudiant |
|---|---|---|
| Jordy-Ardy Himbarwa | jhimb100 (dépôt : jordyHimbarwa) | 300253195 |
| Mena Girgis | MenaGi | 300293273 |

## 2. Sommaire exécutif

Ce document présente la conception tactique du domaine de CAR-HMS et s’adresse au correcteur du cours ainsi qu’à l’équipe de développement. Il contient les hypothèses et décisions de conception, un diagramme de classes UML par sous-domaine et les réalisations (niveaux 1 et 2) des cas d’utilisation. L’implémentation Kotlin correspondante est validée par les 13 contrats Cucumber du livrable 1, qui réussissent tous avec `./gradlew test`.

## 3. Description de l’équipe et des rôles

Les heures n’ont pas été comptabilisées individuellement. La répartition du travail est égale entre les deux membres.

| Membre | Tâches | Pourcentage |
|---|---|---:|
| Jordy-Ardy Himbarwa | Modélisation du domaine, diagrammes de classes UML, implémentation des entités, objets-valeurs, fabriques et dépôts. | 50 % |
| Mena Girgis | Réalisations des cas d’utilisation, diagrammes de séquence UML, contrats Cucumber, définitions d’étapes, stubs et rédaction du rapport. | 50 % |

## 4. Hypothèses et décisions de conception

Les décisions ci-dessous sont relevées dans l’implémentation actuelle. Leur provenance et leur conformité aux contrats initiaux doivent être confirmées par l’équipe.

- Les agrégats Hike, Hiker, SignUp et Trail disposent d’identifiants propres ; les références entre agrégats utilisent ces identifiants.
- Le courriel du randonneur est normalisé (espaces supprimés aux extrémités, minuscules) et unique. L’âge de majorité est de 18 ans ; un tuteur est requis pour un mineur.
- La certification de chef de randonnée détermine le rôle d’organisateur. Elle doit être valide à la date de la randonnée et couvrir sa difficulté.
- La capacité doit être positive, la durée strictement positive, et la date limite doit se situer au plus deux semaines avant la randonnée et au plus tard le jour de celle-ci.
- Le journal des statuts de randonnée conserve le statut, l’auteur et la date de transition.
- La liste d’attente est ordonnée par date d’inscription ; la première inscription en attente est promue lorsqu’une place confirmée se libère.
- La fermeture est possible dès la date limite ; une annulation individuelle est refusée après cette date ou lorsque la randonnée est fermée.
- Seul le propriétaire du profil peut modifier ses informations ; les changements d’adhésion et de certification sont réservés à l’administrateur.
- Les sentiers proviennent de la CCN ; une copie locale sert de solution de repli en cas d’indisponibilité. Le point de rencontre facultatif est limité à 5 km du sentier lorsque sa position est connue.
- Les rappels sont envoyés la veille aux inscrits confirmés ; si la météo est indisponible, le rappel part sans avertissement.
- Les rapports comptent les inscriptions confirmées, et non les présences réelles ; les randonnées annulées comptent zéro participant.
- Les façades coordonnent les règles du domaine, les fabriques créent les entités et les dépôts assurent leur stockage. Les mutations métier principales sont accompagnées d’événements de domaine.

## 5. Modèle du domaine

Les diagrammes distinguent les racines d’agrégats et les objets-valeurs. Les relations entre agrégats sont représentées par des attributs d’identification, sans composition entre racines. Les ports et façades ne sont pas des entités métier.

### 5.1 Randonnées (`hike`)

```mermaid
classDiagram
class Hike {
  <<Entity_AggregateRoot>>
  UUID id
  UUID organizerId
  String trailId
  String title
  String description
  TrailDifficulty difficulty
  Int capacity
  HikeStatus status
  String cancellationReason
  markFull()
  reopen()
  close()
  cancel()
}
class HikeSchedule {
  <<ValueObject>>
  LocalDateTime startDateTime
  Duration expectedDuration
  LocalDate signUpDeadline
}
class StatusChange {
  <<ValueObject>>
  HikeStatus status
  Actor changedBy
  LocalDateTime changedAt
}
class GeoPoint {
  <<ValueObject>>
}
Hike "1" o-- "1" HikeSchedule
Hike "1" o-- "0..*" StatusChange
Hike "1" o-- "0..1" GeoPoint : meetingPoint
```

`organizerId` référence un randonneur et `trailId` un sentier. Une randonnée nouvellement créée est ouverte et possède une entrée initiale dans son historique.

### 5.2 Randonneurs (`hiker`)

```mermaid
classDiagram
class Hiker {
  <<Entity_AggregateRoot>>
  UUID id
  String email
  LocalDate dateOfBirth
  SkillLevel skillLevel
  MembershipStatus membershipStatus
  updateInformation()
  changeMembershipStatus()
  recordLeaderCertification()
}
class PersonalInformation {
  <<ValueObject>>
  String firstName
  String lastName
  String phoneNumber
  String homeAddress
}
class EmergencyContact {
  <<ValueObject>>
  String name
  String phoneNumber
}
class Waiver {
  <<ValueObject>>
  LocalDate acceptedOn
  String legalGuardianName
}
class LeaderCertification {
  <<ValueObject>>
  String certificateNumber
  LocalDate issueDate
  LocalDate expiryDate
  TrailDifficulty organizerLevel
}
Hiker "1" o-- "1" PersonalInformation
Hiker "1" o-- "1" EmergencyContact
Hiker "1" o-- "1" Waiver
Hiker "1" o-- "0..1" LeaderCertification
```

### 5.3 Inscriptions (`signup`)

```mermaid
classDiagram
class SignUp {
  <<Entity_AggregateRoot>>
  UUID id
  UUID hikeId
  UUID hikerId
  LocalDateTime signedUpAt
  SignUpStatus status
  cancel()
  confirm()
}
class SignUpStatus {
  <<enumeration>>
  CONFIRMED
  WAITLISTED
  CANCELLED
}
SignUp "1" --> "1" SignUpStatus : statut
```

Chaque inscription référence exactement une randonnée et un randonneur par leurs identifiants. Une randonnée ou un randonneur peut être associé à plusieurs inscriptions.

### 5.4 Sentiers (`trail`)

```mermaid
classDiagram
class Trail {
  <<Entity_AggregateRoot>>
  String id
  String name
  TrailDifficulty difficulty
  Boolean hikingAllowed
  String startPoint
  isOpenOn()
  distanceTo()
}
class OpeningSeason {
  <<ValueObject>>
  contains()
}
class GeoPoint {
  <<ValueObject>>
}
Trail "1" o-- "1" OpeningSeason
Trail "1" o-- "0..1" GeoPoint : startLocation
Trail "1" o-- "0..*" GeoPoint : route (segments ordonnes)
```

Le tracé est effectivement une liste de listes de points ; le diagramme simplifie cette structure.

### 5.5 Rapports (`reporting`)

```mermaid
classDiagram
class TrailUsageReport {
  <<ValueObject>>
  String trailId
  String trailName
  Int hikeCount
  Int participantCount
  Int cancelledHikeCount
}
class ReportingPeriod {
  <<ValueObject>>
  LocalDate start
  LocalDate end
}
class HikeUsage {
  <<ValueObject>>
  UUID hikeId
  String title
  LocalDateTime startDateTime
  HikeStatus status
  Int participants
}
TrailUsageReport "1" o-- "1" ReportingPeriod
TrailUsageReport "1" o-- "0..*" HikeUsage
```

Le rapport est un objet-valeur calculé, sans racine d’agrégat persistante propre.

### 5.6 Identité et accès (`identity`)

Ce sous-domaine générique ne possède pas d’entité propre dans le paquetage du domaine. Le port applicatif délègue l’authentification à l’infrastructure.

```mermaid
classDiagram
class AuthenticationService {
  <<interface>>
  requireAuthenticated()
  requireAdministrator()
  createCredentials()
}
class SpringAuthenticationService
SpringAuthenticationService ..|> AuthenticationService
```

### 5.7 Notifications (`notification`)

Aucun agrégat de notification n’est défini dans le paquetage du domaine. Les communications et prévisions reposent sur des ports applicatifs.

```mermaid
classDiagram
class EmailService {
  <<interface>>
  send()
}
class WeatherService {
  <<interface>>
  forecast()
}
class SendHikeReminderImpl
SendHikeReminderImpl ..> EmailService
SendHikeReminderImpl ..> WeatherService
```

## 6. Réalisations des cas d’utilisation

Le niveau 1 présente les collaborations entre la commande applicative et les façades ou services. Le niveau 2 détaille les opérations internes des façades. Les scénarios suivants couvrent les commandes observées dans le dépôt, avec les chemins alternatifs métier principaux. Les cas Se connecter, Se déconnecter et Générer le rapport d’utilisation des sentiers sont exclus conformément aux consignes.

### 6.1 Enregistrer un randonneur

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Visiteur
participant A as RegisterHikerImpl
participant I as InvitationCodeService
participant F as HikerFacade
participant S as AuthenticationService
U->>A: registerHiker(query)
A->>I: isValid(code)
A->>F: registerHiker(informations)
F-->>A: hiker
A->>S: createCredentials(id, email, password)
A->>I: markUsed(code)
A-->>U: id
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikerFacade
participant R as HikerRepository
participant B as HikerFactory
participant E as DomainEventEmitter
F->>F: verifier decharge, informations et tuteur
F->>R: findByEmail(email normalise)
alt courriel disponible et donnees valides
F->>B: createHiker(...)
B-->>F: hiker
F->>R: save(hiker)
F->>E: emit(HikerRegistered)
else violation
F-->>F: BusinessRuleViolationException
end
```

### 6.2 Modifier les informations du randonneur

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Utilisateur autorise
participant A as UpdateHikerImpl
participant S as AuthenticationService
participant F as HikerFacade
U->>A: updateHikerInformation(query)
A->>S: requireAuthenticated(id)
A->>A: verifier requesterId = hikerId
A->>F: updateInformation(...)
F-->>A: retour
A-->>U: retour
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikerFacade
participant R as HikerRepository
participant H as Hiker
participant E as DomainEventEmitter
F->>R: findById(hikerId)
R-->>F: hiker
F->>F: valider les donnees applicables
F->>H: updateInformation(...)
F->>R: save(hiker)
F->>E: emit(HikerInformationUpdated)
```

### 6.3 Modifier le statut d’adhésion

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Utilisateur autorise
participant A as UpdateHikerImpl
participant S as AuthenticationService
participant F as HikerFacade
U->>A: updateMembershipStatus(query)
A->>S: requireAdministrator(id)
A->>F: changeMembershipStatus(...)
F-->>A: retour
A-->>U: retour
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikerFacade
participant R as HikerRepository
participant H as Hiker
participant E as DomainEventEmitter
F->>R: findById(hikerId)
R-->>F: hiker
F->>F: valider les donnees applicables
F->>H: changeMembershipStatus(...)
F->>R: save(hiker)
F->>E: emit(MembershipStatusChanged)
```

### 6.4 Enregistrer une certification

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Utilisateur autorise
participant A as UpdateHikerImpl
participant S as AuthenticationService
participant F as HikerFacade
U->>A: recordLeaderCertification(query)
A->>S: requireAdministrator(id)
A->>F: recordLeaderCertification(...)
F-->>A: retour
A-->>U: retour
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikerFacade
participant R as HikerRepository
participant H as Hiker
participant E as DomainEventEmitter
F->>R: findById(hikerId)
R-->>F: hiker
F->>F: valider les donnees applicables
F->>H: recordLeaderCertification(...)
F->>R: save(hiker)
F->>E: emit(LeaderCertificationRecorded)
```

### 6.5 Créer une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Organisateur
participant A as CreateHikeImpl
participant S as AuthenticationService
participant H as HikerFacade
participant C as CcnTrailService
participant T as TrailFacade
participant F as HikeFacade
U->>A: createHike(query)
A->>S: requireAuthenticated(organizerId)
A->>H: findHiker(organizerId)
A->>A: verifier certification
A->>C: findTrail(trailId)
alt CCN disponible et sentier trouve
A->>T: refreshLocalCopy(trail)
else CCN indisponible
A->>T: findLocalTrail(trailId)
end
A->>F: createHike(...)
F-->>A: hike
A-->>U: id
```

**Niveau 2**

```mermaid
sequenceDiagram
participant T as TrailFacade
participant TR as TrailRepository
participant F as HikeFacade
participant B as HikeFactory
participant R as HikeRepository
participant E as DomainEventEmitter
opt actualisation CCN
T->>TR: save(trail)
end
F->>F: verifier saison, certification, horaire, capacite et point de rencontre
F->>B: createHike(...)
B-->>F: hike ouvert
F->>R: save(hike)
F->>E: emit(HikeCreated)
```

### 6.6 Lister les randonnées ouvertes

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Utilisateur
participant A as BrowseHikesImpl
participant F as HikeFacade
participant H as HikerFacade
participant S as AuthenticationService
participant D as DtoAssembler
U->>A: listOpenHikes()
A->>F: findOpenHikes()
F-->>A: randonnées ouvertes
A->>D: summary(hike) pour chaque randonnée
A-->>U: liste
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikeFacade
participant R as HikeRepository
F->>R: findAll()
R-->>F: randonnées
F->>F: filtrer OPEN et trier par date de début
F-->>F: liste
```

### 6.7 Rechercher les randonnées ouvertes

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Utilisateur
participant A as BrowseHikesImpl
participant F as HikeFacade
participant H as HikerFacade
participant S as AuthenticationService
participant D as DtoAssembler
U->>A: searchOpenHikes()
A->>F: findOpenHikes()
F-->>A: randonnées ouvertes
A->>D: summary(hike) pour chaque randonnée
A->>A: filtrer nom du sentier, date et difficulte
A-->>U: liste
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikeFacade
participant R as HikeRepository
F->>R: findAll()
R-->>F: randonnées
F->>F: filtrer OPEN et trier par date de début
F-->>F: liste
```

### 6.8 Lister selon le niveau d’habileté

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Utilisateur
participant A as BrowseHikesImpl
participant F as HikeFacade
participant H as HikerFacade
participant S as AuthenticationService
participant D as DtoAssembler
U->>A: listHikesForSkillLevel()
A->>S: requireAuthenticated(hikerId)
A->>H: getHiker(hikerId)
A->>F: findOpenHikes()
F-->>A: randonnées ouvertes
A->>A: filtrer selon skillLevel.canJoin
A->>D: summary(hike) pour chaque randonnée
A-->>U: liste
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikeFacade
participant R as HikeRepository
F->>R: findAll()
R-->>F: randonnées
F->>F: filtrer OPEN et trier par date de début
F-->>F: liste
participant H as HikerFacade
participant HR as HikerRepository
H->>HR: findById(hikerId)
HR-->>H: hiker
```

### 6.9 S’inscrire à une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Randonneur
participant A as SignUpForHikeImpl
participant S as AuthenticationService
participant H as HikerFacade
participant F as HikeFacade
participant P as SignUpFacade
participant M as EmailService
U->>A: signUpForHike(query)
A->>S: requireAuthenticated(hikerId)
A->>H: getHiker(hikerId)
A->>F: getHike(hikeId)
A->>P: signUp(hike, hiker, now)
alt inscription confirmee
A->>P: remainingSpots(hike)
opt aucune place
A->>F: markFull(hikeId, actor, now)
end
A->>M: send(confirmation)
else liste attente
A->>P: waitlistPosition(signUp)
A->>M: send(position)
end
A-->>U: SignUpResultDto
```

**Niveau 2**

```mermaid
sequenceDiagram
participant P as SignUpFacade
participant R as SignUpRepository
participant B as SignUpFactory
participant E as DomainEventEmitter
participant F as HikeFacade
participant HR as HikeRepository
participant H as Hike
P->>P: verifier adhesion, statut et niveau
P->>R: findByHikeId(hikeId)
P->>P: verifier absence de doublon et places
P->>B: createSignUp(...)
B-->>P: signUp
P->>R: save(signUp)
alt CONFIRMED
P->>E: emit(HikerSignedUp)
else WAITLISTED
P->>R: findByHikeId(hikeId)
P->>E: emit(HikerWaitlisted)
end
opt derniere place confirmee
F->>HR: findById(hikeId)
F->>H: markFull(actor, now)
F->>HR: save(hike)
F->>E: emit(HikeBecameFull)
end
```

### 6.10 Annuler une inscription

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Randonneur
participant A as CancelSignUpImpl
participant S as AuthenticationService
participant P as SignUpFacade
participant F as HikeFacade
participant H as HikerFacade
participant M as EmailService
U->>A: cancelSignUp(query)
A->>S: requireAuthenticated(hikerId)
A->>P: getSignUp(signUpId)
A->>A: verifier proprietaire
A->>F: getHike(hikeId)
A->>P: cancel(signUp, hike, now)
alt promotion
A->>H: getHiker(promoted.hikerId)
A->>M: send(promotion)
else aucune promotion
A->>P: remainingSpots(hike) si FULL
opt place disponible et FULL
A->>F: reopen(hikeId, actor, now)
end
end
```

**Niveau 2**

```mermaid
sequenceDiagram
participant P as SignUpFacade
participant S as SignUp
participant R as SignUpRepository
participant E as DomainEventEmitter
participant N as SignUp promue
participant F as HikeFacade
participant H as Hike
participant HR as HikeRepository
P->>P: verifier date limite et statut
P->>S: cancel()
P->>R: save(signUp)
P->>E: emit(SignUpCancelled)
opt inscription initialement confirmee
P->>R: findByHikeId(hikeId)
P->>P: trier liste attente
opt liste non vide
P->>N: confirm()
P->>R: save(next)
P->>E: emit(WaitlistedHikerPromoted)
end
end
opt reouverture necessaire
F->>HR: findById(hikeId)
F->>H: reopen(actor, now)
F->>HR: save(hike)
F->>E: emit(HikeReopened)
end
```

### 6.11 Annuler une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Organisateur ou administrateur
participant A as CancelHikeImpl
participant S as AuthenticationService
participant F as HikeFacade
participant P as SignUpFacade
participant H as HikerFacade
participant M as EmailService
U->>A: cancelHike(query)
A->>S: requireAuthenticated(requesterId)
A->>F: getHike(hikeId)
A->>A: verifier organisateur ou administrateur
A->>F: cancel(hikeId, actor, reason, now)
A->>P: cancelAllForHike(hikeId, now)
loop inscriptions annulees
A->>H: getHiker(hikerId)
A->>M: send(annulation et motif)
end
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikeFacade
participant R as HikeRepository
participant H as Hike
participant E as DomainEventEmitter
participant P as SignUpFacade
participant SR as SignUpRepository
participant S as SignUp
F->>R: findById(hikeId)
F->>H: cancel(actor, reason, now)
H->>H: verifier motif et date, enregistrer transition
F->>R: save(hike)
F->>E: emit(HikeCancelled)
P->>SR: findByHikeId(hikeId)
loop inscriptions actives
P->>S: cancel()
P->>SR: save(signUp)
P->>E: emit(SignUpCancelled)
end
```

### 6.12 Fermer une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Systeme
participant A as CloseHikeImpl
participant F as HikeFacade
U->>A: closeHike(query)
A->>F: close(hikeId, now)
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikeFacade
participant R as HikeRepository
participant H as Hike
participant E as DomainEventEmitter
F->>R: findById(hikeId)
F->>H: close(now)
H->>H: verifier date limite et statut
alt transition effectuee
F->>R: save(hike)
F->>E: emit(HikeClosed)
else aucune transition
H-->>F: false
end
```

### 6.13 Envoyer un rappel

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Systeme
participant A as SendHikeReminderImpl
participant F as HikeFacade
participant T as TrailFacade
participant W as WeatherService
participant P as SignUpFacade
participant H as HikerFacade
participant M as EmailService
U->>A: sendHikeReminder(query)
A->>F: getHike(hikeId)
A->>A: verifier non-annulation et date (veille)
A->>T: findLocalTrail(trailId)
opt position connue
A->>W: forecast(location, date)
end
A->>P: confirmedSignUps(hikeId)
loop inscriptions confirmees
A->>H: getHiker(hikerId)
A->>M: send(rappel avec avertissement si applicable)
end
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as HikeFacade
participant R as HikeRepository
participant T as TrailFacade
participant TR as TrailRepository
participant P as SignUpFacade
participant SR as SignUpRepository
participant H as HikerFacade
participant HR as HikerRepository
F->>R: findById(hikeId)
T->>TR: findById(trailId)
P->>SR: findByHikeId(hikeId)
P->>P: filtrer CONFIRMED
loop destinataires
H->>HR: findById(hikerId)
end
```

### 6.14 Consulter ses inscriptions

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Randonneur
participant A as ViewMySignUpsImpl
participant S as AuthenticationService
participant P as SignUpFacade
participant F as HikeFacade
participant D as DtoAssembler
U->>A: listMySignUps(query)
A->>S: requireAuthenticated(hikerId)
A->>P: signUpsOf(hikerId)
loop inscriptions
A->>F: getHike(hikeId)
opt WAITLISTED
A->>P: waitlistPosition(signUp)
end
A->>D: summary(hike)
end
A-->>U: liste
```

**Niveau 2**

```mermaid
sequenceDiagram
participant P as SignUpFacade
participant R as SignUpRepository
participant F as HikeFacade
participant HR as HikeRepository
P->>R: findByHikerId(hikerId)
P->>P: trier du plus recent au plus ancien
loop inscriptions
F->>HR: findById(hikeId)
opt liste attente
P->>R: findByHikeId(hikeId)
P->>P: calculer position
end
end
```

## 7. Déclaration d’utilisation de l’IA générative

Aucun outil d’IA générative n’a été utilisé pour la conception (sections 4, 5 et 6).

- **Outil :** Claude Code (extension VS Code), modèle Claude Opus 5.5 d’Anthropic (`claude-opus-5-5`).
- **Utilisation :** implémentation du code à partir de nos diagrammes, soit les paquetages `domain.*`, les commandes de `application.usecases.implementation`, les interfaces de `application.services`, ainsi que les stubs et les définitions d’étapes Cucumber de `src/test`, et le workflow `.github/workflows/contracts.yml`. L’outil a aussi servi à rédiger la page couverture, le sommaire exécutif, cette déclaration et les références.
- **Vérification :** `./gradlew test` au commit `e49fcf8` (13 contrats, 69 scénarios, aucun échec) et relecture du code par l’équipe.

## 8. Références

- CAR-Req-01, *Document des exigences initiales du système CAR-HMS*.
- SEG 3502, *Livrable 1 : domaine initial*, Groupe 17, automne 2026.
- SEG 3502, *Livrable 2 : Domaine*, énoncé, automne 2026.
- [Dépôt GitHub du groupe 17](https://github.com/jordyHimbarwa/SEG3502_Groupe-17), commit `e49fcf8d2af26a33ed415003e714f65e945d7273` (livrable 2).
- [Code du domaine](https://github.com/jordyHimbarwa/SEG3502_Groupe-17/tree/e49fcf8d2af26a33ed415003e714f65e945d7273/src/main/kotlin/ca/cairn/hms/domain).
- [Implémentations applicatives](https://github.com/jordyHimbarwa/SEG3502_Groupe-17/tree/e49fcf8d2af26a33ed415003e714f65e945d7273/src/main/kotlin/ca/cairn/hms/application/usecases/implementation).
- SEG3102-Fall2026, *auction-system-tutorials*, branche `uc_realization`, <https://github.com/SEG3102-Fall2026/auction-system-tutorials>.
- [Cucumber](https://cucumber.io/docs/).
- [Mermaid](https://mermaid.js.org/).
- Anthropic, *Claude Code*, https://www.anthropic.com/claude-code.
- LLM Guidelines, *Declare usage*, https://llm-guidelines.org/guidelines/declare-usage/.
