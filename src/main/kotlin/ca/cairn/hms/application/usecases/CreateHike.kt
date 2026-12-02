package ca.cairn.hms.application.usecases

import ca.cairn.hms.application.dtos.queries.CreateHikeQuery
import ca.cairn.hms.application.dtos.queries.ListTrailsQuery
import ca.cairn.hms.application.dtos.results.TrailDto
import java.util.UUID

/** Cas d'utilisation : Créer une randonnée (priorité 1). */
interface CreateHike {
    /** Enregistre la randonnée comme ouverte et retourne son identifiant unique. */
    fun createHike(query: CreateHikeQuery): UUID

    /** Sentiers de la CCN où la randonnée est permise, proposés à l'organisateur. */
    fun listTrails(query: ListTrailsQuery): List<TrailDto>
}
