package ca.cairn.hms.application.services

import java.util.UUID

/** Sous-domaine générique Identité : authentification, sessions et rôles, fournis par l'infrastructure de sécurité. */
interface AuthenticationService {
    /** Vrai si [userId] est l'utilisateur authentifié de la session courante. */
    fun isAuthenticated(userId: UUID): Boolean

    fun isAdministrator(userId: UUID): Boolean

    fun createCredentials(
        userId: UUID,
        email: String,
        password: String,
    )

    /**
     * Vérifie les identifiants et ouvre une session authentifiée.
     * @return l'identifiant de l'utilisateur connecté.
     * @throws ca.cairn.hms.domain.shared.UnauthenticatedException si les identifiants sont invalides (message générique).
     */
    fun logIn(
        email: String,
        password: String,
    ): UUID

    /** Ferme la session courante et invalide ses jetons. */
    fun logOut()

    /** Courriel du compte de l'utilisateur ; null s'il n'a pas de compte. */
    fun emailOf(userId: UUID): String?
}
