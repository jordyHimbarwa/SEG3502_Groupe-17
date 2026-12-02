# Sous-domaine : Identité et accès (`domain.identity`)

**Type :** générique

Authentification et autorisation des utilisateurs.

- **Rôles :** visiteur (sans compte), randonneur, organisateur de randonnée, administrateur.
- **Règles clés :** toute fonctionnalité autre que la consultation des randonnées ouvertes exige une authentification et une autorisation ; les informations sur les randonneurs sont stockées de façon sécuritaire (chiffrement).
- **Réalisation :** sous-domaine générique sans modèle propre dans `domain`. La couche application déclare le port `AuthenticationService` ; l'infrastructure le réalise avec Spring Security (`infrastructure.security` : session, BCrypt, CSRF) et chiffre les informations personnelles (`infrastructure.persistence.PersonalDataCipher`).
- **Cas d'utilisation :** Se connecter (`LogIn`), Se déconnecter (`LogOut`).
