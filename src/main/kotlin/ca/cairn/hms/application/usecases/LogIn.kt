package ca.cairn.hms.application.usecases

import ca.cairn.hms.application.dtos.queries.LogInQuery
import ca.cairn.hms.application.dtos.results.SessionDto
import java.util.UUID

/** Cas d'utilisation : Se connecter. */
interface LogIn {
    /** Vérifie les identifiants, ouvre une session et retourne les rôles de l'utilisateur. */
    fun logIn(query: LogInQuery): SessionDto

    /** Session de l'utilisateur déjà connecté, avec ses rôles actuels. */
    fun currentSession(userId: UUID): SessionDto
}
