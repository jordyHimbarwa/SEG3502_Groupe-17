package ca.cairn.hms.application.usecases

import ca.cairn.hms.application.dtos.queries.CloseHikeQuery

/** Cas d'utilisation : Fermer une randonnée (priorité 2). Déclenché par le système. */
interface CloseHike {
    fun closeHike(query: CloseHikeQuery)

    /** Ferme toutes les randonnées dont la date limite est atteinte ; appelée par l'ordonnanceur. Retourne le nombre de randonnées fermées. */
    fun closeDueHikes(): Int
}
