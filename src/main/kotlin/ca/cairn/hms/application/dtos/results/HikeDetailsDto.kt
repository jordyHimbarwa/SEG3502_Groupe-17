package ca.cairn.hms.application.dtos.results

import ca.cairn.hms.application.dtos.queries.CoordinatesDto
import ca.cairn.hms.domain.signup.SignUpStatus
import ca.cairn.hms.domain.trail.TrailDifficulty
import java.util.UUID

/** Détails d'une randonnée : résumé, sentier (tracé pour la carte) et inscription éventuelle du randonneur connecté. */
data class HikeDetailsDto(
    val summary: HikeSummaryDto,
    val trail: TrailDto?,
    val cancellationReason: String?,
    val mySignUpId: UUID?,
    val mySignUpStatus: SignUpStatus?,
    val myWaitlistPosition: Int?,
)

data class TrailDto(
    val trailId: String,
    val name: String,
    val difficulty: TrailDifficulty,
    /** Saison d'ouverture, au format MM-JJ (bornes incluses). */
    val seasonStart: String,
    val seasonEnd: String,
    val hikingAllowed: Boolean,
    val startPoint: String,
    val startLocation: CoordinatesDto?,
    val route: List<List<CoordinatesDto>>,
)
