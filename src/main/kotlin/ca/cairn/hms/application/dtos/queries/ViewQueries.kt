package ca.cairn.hms.application.dtos.queries

import java.time.LocalDate
import java.util.UUID

/** Détails d'une randonnée ; [requesterId] est null pour un visiteur. */
data class GetHikeDetailsQuery(
    val requesterId: UUID?,
    val hikeId: UUID,
)

data class ListMySignUpsQuery(
    val hikerId: UUID,
)

/** Randonnées gérées : celles de l'organisateur, ou toutes pour un administrateur. */
data class ListManagedHikesQuery(
    val requesterId: UUID,
)

/** Sentiers proposés à l'organisateur ou à l'administrateur. */
data class ListTrailsQuery(
    val requesterId: UUID,
)

data class TrailUsageReportQuery(
    val administratorId: UUID,
    val trailId: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
)
