package ca.cairn.hms.application.dtos.results

import ca.cairn.hms.domain.hike.HikeStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class HikeUsageDto(
    val hikeId: UUID,
    val title: String,
    val startDateTime: LocalDateTime,
    val status: HikeStatus,
    val participants: Int,
)

data class TrailUsageReportDto(
    val trailId: String,
    val trailName: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int,
    val hikes: List<HikeUsageDto>,
)
