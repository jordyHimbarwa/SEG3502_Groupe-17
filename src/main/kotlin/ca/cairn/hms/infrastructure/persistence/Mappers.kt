package ca.cairn.hms.infrastructure.persistence

import ca.cairn.hms.domain.hike.Hike
import ca.cairn.hms.domain.hike.HikeSchedule
import ca.cairn.hms.domain.hike.StatusChange
import ca.cairn.hms.domain.hiker.EmergencyContact
import ca.cairn.hms.domain.hiker.Hiker
import ca.cairn.hms.domain.hiker.LeaderCertification
import ca.cairn.hms.domain.hiker.PersonalInformation
import ca.cairn.hms.domain.hiker.Waiver
import ca.cairn.hms.domain.shared.Actor
import ca.cairn.hms.domain.shared.GeoPoint
import ca.cairn.hms.domain.signup.SignUp
import ca.cairn.hms.domain.trail.OpeningSeason
import ca.cairn.hms.domain.trail.Trail
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import java.time.Duration
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter

/** Traduction entre le modèle du domaine et le modèle de persistance. */
internal object Mappers {
    private val json = jacksonObjectMapper()
    private val MONTH_DAY = DateTimeFormatter.ofPattern("MM-dd")

    // ------------------------------------------------------------------ randonnées

    fun Hike.toEntity() =
        HikeEntity(
            id = id,
            organizerId = organizerId,
            trailId = trailId,
            title = title,
            description = description,
            startDateTime = schedule.startDateTime,
            expectedDurationMinutes = schedule.expectedDuration.toMinutes(),
            signUpDeadline = schedule.signUpDeadline,
            difficulty = difficulty,
            capacity = capacity,
            status = status,
            cancellationReason = cancellationReason,
            meetingLatitude = meetingPoint?.latitude,
            meetingLongitude = meetingPoint?.longitude,
            statusHistory =
                statusHistory.map {
                    val actor = it.changedBy
                    StatusChangeEmbeddable(
                        status = it.status,
                        actorType = if (actor is Actor.User) "USER" else "SYSTEM",
                        actorId = (actor as? Actor.User)?.id,
                        changedAt = it.changedAt,
                    )
                }.toMutableList(),
        )

    fun HikeEntity.toDomain() =
        Hike(
            id = id,
            organizerId = organizerId,
            trailId = trailId,
            title = title,
            description = description,
            schedule = HikeSchedule(startDateTime, Duration.ofMinutes(expectedDurationMinutes), signUpDeadline),
            difficulty = difficulty,
            capacity = capacity,
            status = status,
            statusHistory =
                statusHistory.map {
                    StatusChange(it.status, if (it.actorType == "USER") Actor.User(it.actorId!!) else Actor.System, it.changedAt)
                },
            cancellationReason = cancellationReason,
            meetingPoint = point(meetingLatitude, meetingLongitude),
        )

    // ------------------------------------------------------------------ randonneurs

    fun Hiker.toEntity() =
        HikerEntity(
            id = id,
            email = email,
            firstName = personalInformation.firstName,
            lastName = personalInformation.lastName,
            phoneNumber = personalInformation.phoneNumber,
            homeAddress = personalInformation.homeAddress,
            dateOfBirth = dateOfBirth.toString(),
            emergencyContactName = emergencyContact.name,
            emergencyContactPhone = emergencyContact.phoneNumber,
            skillLevel = skillLevel,
            waiverAcceptedOn = waiver.acceptedOn,
            legalGuardianName = waiver.legalGuardianName,
            membershipStatus = membershipStatus,
            certificateNumber = leaderCertification?.certificateNumber,
            certificateIssueDate = leaderCertification?.issueDate,
            certificateExpiryDate = leaderCertification?.expiryDate,
            organizerLevel = leaderCertification?.organizerLevel,
        )

    fun HikerEntity.toDomain() =
        Hiker(
            id = id,
            email = email,
            personalInformation = PersonalInformation(firstName, lastName, phoneNumber, homeAddress),
            dateOfBirth = LocalDate.parse(dateOfBirth),
            emergencyContact = EmergencyContact(emergencyContactName, emergencyContactPhone),
            skillLevel = skillLevel,
            waiver = Waiver(waiverAcceptedOn, legalGuardianName),
            membershipStatus = membershipStatus,
            leaderCertification =
                certificateNumber?.let {
                    LeaderCertification(it, certificateIssueDate!!, certificateExpiryDate!!, organizerLevel!!)
                },
        )

    // ------------------------------------------------------------------ inscriptions

    fun SignUp.toEntity() = SignUpEntity(id, hikeId, hikerId, signedUpAt, status)

    fun SignUpEntity.toDomain() = SignUp(id, hikeId, hikerId, signedUpAt, status)

    // ------------------------------------------------------------------ sentiers

    fun Trail.toEntity() =
        TrailEntity(
            id = id,
            name = name,
            difficulty = difficulty,
            seasonStart = openingSeason.start.format(MONTH_DAY),
            seasonEnd = openingSeason.end.format(MONTH_DAY),
            hikingAllowed = hikingAllowed,
            startPoint = startPoint,
            startLatitude = startLocation?.latitude,
            startLongitude = startLocation?.longitude,
            routeJson = json.writeValueAsString(route.map { segment -> segment.map { listOf(it.latitude, it.longitude) } }),
        )

    fun TrailEntity.toDomain() =
        Trail(
            id = id,
            name = name,
            difficulty = difficulty,
            openingSeason = OpeningSeason(MonthDay.parse("--$seasonStart"), MonthDay.parse("--$seasonEnd")),
            hikingAllowed = hikingAllowed,
            startPoint = startPoint,
            startLocation = point(startLatitude, startLongitude),
            route =
                routeJson?.let { raw ->
                    json.readValue<List<List<List<Double>>>>(raw).map { segment -> segment.map { GeoPoint(it[0], it[1]) } }
                } ?: emptyList(),
        )

    private fun point(
        latitude: Double?,
        longitude: Double?,
    ) = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null
}
