package ca.cairn.hms.application.usecases.implementation

import ca.cairn.hms.application.dtos.queries.CoordinatesDto
import ca.cairn.hms.application.dtos.queries.EmergencyContactDto
import ca.cairn.hms.application.dtos.results.HikeSummaryDto
import ca.cairn.hms.application.dtos.results.HikerProfileDto
import ca.cairn.hms.application.dtos.results.LeaderCertificationDto
import ca.cairn.hms.application.dtos.results.TrailDto
import ca.cairn.hms.domain.hike.Hike
import ca.cairn.hms.domain.hiker.Hiker
import ca.cairn.hms.domain.hiker.HikerFacade
import ca.cairn.hms.domain.signup.SignUpFacade
import ca.cairn.hms.domain.trail.Trail
import ca.cairn.hms.domain.trail.TrailFacade
import org.springframework.stereotype.Component
import java.time.format.DateTimeFormatter

/** Traduit les agrégats du domaine en DTO de résultat pour les commandes de l'application. */
@Component
class DtoAssembler(
    private val hikerFacade: HikerFacade,
    private val signUpFacade: SignUpFacade,
    private val trailFacade: TrailFacade,
) {
    fun summary(hike: Hike) =
        HikeSummaryDto(
            hikeId = hike.id,
            title = hike.title,
            description = hike.description,
            trailName = trailFacade.findLocalTrail(hike.trailId)?.name ?: hike.trailId,
            difficulty = hike.difficulty,
            startDateTime = hike.schedule.startDateTime,
            expectedDuration = hike.schedule.expectedDuration,
            signUpDeadline = hike.schedule.signUpDeadline,
            organizerName = hikerFacade.findHiker(hike.organizerId)?.fullName ?: "",
            remainingSpots = signUpFacade.remainingSpots(hike),
            status = hike.status,
            trailId = hike.trailId,
            capacity = hike.capacity,
            waitlistCount = signUpFacade.waitlist(hike.id).size,
            meetingPoint = hike.meetingPoint?.let(CoordinatesDto::of),
        )

    fun trail(trail: Trail) =
        TrailDto(
            trailId = trail.id,
            name = trail.name,
            difficulty = trail.difficulty,
            seasonStart = trail.openingSeason.start.format(MONTH_DAY),
            seasonEnd = trail.openingSeason.end.format(MONTH_DAY),
            hikingAllowed = trail.hikingAllowed,
            startPoint = trail.startPoint,
            startLocation = trail.startLocation?.let(CoordinatesDto::of),
            route = trail.route.map { segment -> segment.map(CoordinatesDto::of) },
        )

    fun profile(hiker: Hiker) =
        HikerProfileDto(
            hikerId = hiker.id,
            email = hiker.email,
            firstName = hiker.personalInformation.firstName,
            lastName = hiker.personalInformation.lastName,
            phoneNumber = hiker.personalInformation.phoneNumber,
            homeAddress = hiker.personalInformation.homeAddress,
            dateOfBirth = hiker.dateOfBirth,
            emergencyContact = EmergencyContactDto(hiker.emergencyContact.name, hiker.emergencyContact.phoneNumber),
            skillLevel = hiker.skillLevel,
            membershipStatus = hiker.membershipStatus,
            legalGuardianName = hiker.waiver.legalGuardianName,
            leaderCertification =
                hiker.leaderCertification?.let {
                    LeaderCertificationDto(it.certificateNumber, it.issueDate, it.expiryDate, it.organizerLevel)
                },
        )

    companion object {
        private val MONTH_DAY = DateTimeFormatter.ofPattern("MM-dd")
    }
}
