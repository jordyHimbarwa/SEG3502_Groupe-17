package ca.cairn.hms.infrastructure.persistence

import ca.cairn.hms.domain.hike.Hike
import ca.cairn.hms.domain.hike.HikeFactory
import ca.cairn.hms.domain.hike.HikeSchedule
import ca.cairn.hms.domain.hiker.EmergencyContact
import ca.cairn.hms.domain.hiker.Hiker
import ca.cairn.hms.domain.hiker.HikerFactory
import ca.cairn.hms.domain.hiker.PersonalInformation
import ca.cairn.hms.domain.hiker.SkillLevel
import ca.cairn.hms.domain.hiker.Waiver
import ca.cairn.hms.domain.shared.GeoPoint
import ca.cairn.hms.domain.signup.SignUp
import ca.cairn.hms.domain.signup.SignUpFactory
import ca.cairn.hms.domain.signup.SignUpStatus
import ca.cairn.hms.domain.trail.TrailDifficulty
import org.springframework.stereotype.Component
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/*
 * Fabriques du domaine. Les identifiants sont des UUID aléatoires générés par l'application,
 * ce qui permet d'émettre les événements de domaine avant même l'écriture en base.
 */

@Component
class UuidHikeFactory : HikeFactory {
    override fun createHike(
        organizerId: UUID,
        trailId: String,
        title: String,
        description: String,
        schedule: HikeSchedule,
        difficulty: TrailDifficulty,
        capacity: Int,
        createdAt: LocalDateTime,
        meetingPoint: GeoPoint?,
    ): Hike =
        Hike.open(UUID.randomUUID(), organizerId, trailId, title, description, schedule, difficulty, capacity, createdAt, meetingPoint)
}

@Component
class UuidHikerFactory : HikerFactory {
    override fun createHiker(
        email: String,
        personalInformation: PersonalInformation,
        dateOfBirth: LocalDate,
        emergencyContact: EmergencyContact,
        skillLevel: SkillLevel,
        waiver: Waiver,
    ): Hiker = Hiker(UUID.randomUUID(), email, personalInformation, dateOfBirth, emergencyContact, skillLevel, waiver)
}

@Component
class UuidSignUpFactory : SignUpFactory {
    override fun createSignUp(
        hikeId: UUID,
        hikerId: UUID,
        status: SignUpStatus,
        signedUpAt: LocalDateTime,
    ): SignUp = SignUp(UUID.randomUUID(), hikeId, hikerId, signedUpAt, status)
}
