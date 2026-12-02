package ca.cairn.hms.domain.reporting

import ca.cairn.hms.domain.hike.HikeStatus
import ca.cairn.hms.domain.shared.violation
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/** Objet-valeur : période d'un rapport (bornes incluses). */
data class ReportingPeriod(
    val start: LocalDate,
    val end: LocalDate,
) {
    init {
        if (start.isAfter(end)) violation("période invalide")
    }
}

/** Objet-valeur : une randonnée retenue dans le rapport. */
data class HikeUsage(
    val hikeId: UUID,
    val title: String,
    val startDateTime: LocalDateTime,
    val status: HikeStatus,
    /** Inscriptions confirmées ; 0 pour une randonnée annulée. */
    val participants: Int,
)

/**
 * Objet-valeur : rapport d'utilisation d'un sentier sur une période. Les participants sont les inscriptions
 * confirmées des randonnées non annulées (le système ne suit pas la présence le jour même).
 */
data class TrailUsageReport(
    val trailId: String,
    val trailName: String,
    val period: ReportingPeriod,
    val hikes: List<HikeUsage>,
) {
    val hikeCount: Int get() = hikes.size
    val participantCount: Int get() = hikes.sumOf { it.participants }
    val cancelledHikeCount: Int get() = hikes.count { it.status == HikeStatus.CANCELLED }
}
