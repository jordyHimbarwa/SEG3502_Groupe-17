package ca.cairn.hms.domain.reporting

import ca.cairn.hms.domain.hike.Hike
import ca.cairn.hms.domain.hike.HikeStatus
import ca.cairn.hms.domain.trail.Trail
import org.springframework.stereotype.Service
import java.util.UUID

/** Façade du sous-domaine Rapports. Lecture seule : aucun agrégat n'est modifié. */
@Service
class ReportingFacade {
    /**
     * Calcule le rapport d'utilisation d'un sentier à partir des randonnées de la période
     * et du nombre d'inscriptions confirmées de chacune.
     */
    fun trailUsage(
        trail: Trail,
        period: ReportingPeriod,
        hikes: List<Hike>,
        confirmedSignUps: (UUID) -> Int,
    ): TrailUsageReport {
        val usages =
            hikes
                .filter { it.trailId == trail.id && !it.schedule.startDate.isBefore(period.start) && !it.schedule.startDate.isAfter(period.end) }
                .sortedBy { it.schedule.startDateTime }
                .map {
                    HikeUsage(
                        hikeId = it.id,
                        title = it.title,
                        startDateTime = it.schedule.startDateTime,
                        status = it.status,
                        participants = if (it.status == HikeStatus.CANCELLED) 0 else confirmedSignUps(it.id),
                    )
                }
        return TrailUsageReport(trail.id, trail.name, period, usages)
    }
}
