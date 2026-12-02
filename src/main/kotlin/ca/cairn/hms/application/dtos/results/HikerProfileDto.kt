package ca.cairn.hms.application.dtos.results

import ca.cairn.hms.application.dtos.queries.EmergencyContactDto
import ca.cairn.hms.domain.hiker.MembershipStatus
import ca.cairn.hms.domain.hiker.SkillLevel
import ca.cairn.hms.domain.trail.TrailDifficulty
import java.time.LocalDate
import java.util.UUID

data class LeaderCertificationDto(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: TrailDifficulty,
)

/** Informations personnelles d'un randonneur ; visibles seulement par lui-même et par un administrateur. */
data class HikerProfileDto(
    val hikerId: UUID,
    val email: String,
    val firstName: String,
    val lastName: String,
    val phoneNumber: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContact: EmergencyContactDto,
    val skillLevel: SkillLevel,
    val membershipStatus: MembershipStatus,
    val legalGuardianName: String?,
    val leaderCertification: LeaderCertificationDto?,
)
