package ca.cairn.hms.application.usecases

import ca.cairn.hms.application.dtos.queries.LogOutQuery

/** Cas d'utilisation : Se déconnecter. */
interface LogOut {
    /** Ferme la session et invalide ses jetons ; l'utilisateur redevient visiteur. */
    fun logOut(query: LogOutQuery)
}
