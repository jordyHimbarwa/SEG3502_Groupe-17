package ca.cairn.hms.application.usecases.implementation

import ca.cairn.hms.application.dtos.queries.ListTrailsQuery
import ca.cairn.hms.application.dtos.queries.TrailUsageReportQuery
import ca.cairn.hms.application.dtos.results.HikeUsageDto
import ca.cairn.hms.application.dtos.results.TrailDto
import ca.cairn.hms.application.dtos.results.TrailUsageReportDto
import ca.cairn.hms.application.services.AuthenticationService
import ca.cairn.hms.application.usecases.GenerateTrailUsageReport
import ca.cairn.hms.domain.hike.HikeFacade
import ca.cairn.hms.domain.reporting.ReportingFacade
import ca.cairn.hms.domain.reporting.ReportingPeriod
import ca.cairn.hms.domain.shared.EntityNotFoundException
import ca.cairn.hms.domain.signup.SignUpFacade
import ca.cairn.hms.domain.trail.TrailFacade
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GenerateTrailUsageReportImpl(
    private val authenticationService: AuthenticationService,
    private val trailFacade: TrailFacade,
    private val hikeFacade: HikeFacade,
    private val signUpFacade: SignUpFacade,
    private val reportingFacade: ReportingFacade,
    private val assembler: DtoAssembler,
) : GenerateTrailUsageReport {
    override fun listTrails(query: ListTrailsQuery): List<TrailDto> {
        authenticationService.requireAdministrator(query.requesterId)
        return trailFacade.listLocalTrails().map(assembler::trail)
    }

    override fun generateTrailUsageReport(query: TrailUsageReportQuery): TrailUsageReportDto {
        authenticationService.requireAdministrator(query.administratorId)
        val period = ReportingPeriod(query.startDate, query.endDate)
        val trail = trailFacade.findLocalTrail(query.trailId) ?: throw EntityNotFoundException("sentier introuvable")
        val hikes = hikeFacade.findHikesOnTrail(trail.id, period.start, period.end)
        val report = reportingFacade.trailUsage(trail, period, hikes) { signUpFacade.confirmedSignUps(it).size }

        return TrailUsageReportDto(
            trailId = report.trailId,
            trailName = report.trailName,
            startDate = period.start,
            endDate = period.end,
            hikeCount = report.hikeCount,
            participantCount = report.participantCount,
            cancelledHikeCount = report.cancelledHikeCount,
            hikes = report.hikes.map { HikeUsageDto(it.hikeId, it.title, it.startDateTime, it.status, it.participants) },
        )
    }
}
