package ca.cairn.hms.application.usecases

import ca.cairn.hms.application.dtos.queries.CancelHikeQuery
import ca.cairn.hms.application.dtos.queries.ListManagedHikesQuery
import ca.cairn.hms.application.dtos.results.HikeSummaryDto

/** Cas d'utilisation : Annuler une randonnée (priorité 8). */
interface CancelHike {
    fun cancelHike(query: CancelHikeQuery)

    /** Randonnées que le demandeur peut annuler : les siennes (organisateur) ou toutes (administrateur). */
    fun listManagedHikes(query: ListManagedHikesQuery): List<HikeSummaryDto>
}
