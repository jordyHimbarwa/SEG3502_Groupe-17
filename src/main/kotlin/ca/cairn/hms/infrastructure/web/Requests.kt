package ca.cairn.hms.infrastructure.web

import ca.cairn.hms.application.dtos.queries.CoordinatesDto
import ca.cairn.hms.application.dtos.queries.EmergencyContactDto
import ca.cairn.hms.domain.hiker.MembershipStatus
import ca.cairn.hms.domain.hiker.SkillLevel
import ca.cairn.hms.domain.trail.TrailDifficulty
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/*
 * Corps des requêtes de l'API Web. Validation syntaxique seulement : les règles métier
 * sont vérifiées par le domaine. L'identifiant de l'acteur ne vient jamais du corps de la requête :
 * il est tiré de la session authentifiée.
 */

data class LogInRequest(
    @field:NotBlank val email: String = "",
    @field:NotBlank val password: String = "",
)

data class CoordinatesRequest(
    @field:Min(-90) @field:Max(90) val latitude: Double,
    @field:Min(-180) @field:Max(180) val longitude: Double,
) {
    fun toDto() = CoordinatesDto(latitude, longitude)
}

data class CreateHikeRequest(
    @field:NotBlank @field:Size(max = 200) val title: String = "",
    @field:Size(max = 4000) val description: String = "",
    @field:NotBlank val trailId: String = "",
    @field:NotNull val startDateTime: LocalDateTime?,
    @field:Min(15) @field:Max(24 * 60) val expectedDurationMinutes: Long = 0,
    @field:NotNull val signUpDeadline: LocalDate?,
    val capacity: Int = 0,
    @field:Valid val meetingPoint: CoordinatesRequest? = null,
)

data class CancelHikeRequest(
    @field:Size(max = 2000) val reason: String = "",
)

data class EmergencyContactRequest(
    val name: String = "",
    val phoneNumber: String = "",
) {
    fun toDto() = EmergencyContactDto(name.trim(), phoneNumber.trim())
}

data class RegisterHikerRequest(
    val invitationCode: String = "",
    @field:NotBlank @field:Email val email: String = "",
    /** Politique de mot de passe : au moins 8 caractères. */
    @field:Size(min = 8, max = 128, message = "le mot de passe doit contenir au moins 8 caractères") val password: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phoneNumber: String = "",
    val homeAddress: String = "",
    @field:NotNull val dateOfBirth: LocalDate?,
    @field:Valid val emergencyContact: EmergencyContactRequest = EmergencyContactRequest(),
    @field:NotNull val skillLevel: SkillLevel?,
    val waiverAccepted: Boolean = false,
    val legalGuardianName: String? = null,
)

data class UpdateProfileRequest(
    val firstName: String = "",
    val lastName: String = "",
    val phoneNumber: String = "",
    val homeAddress: String = "",
    @field:Valid val emergencyContact: EmergencyContactRequest = EmergencyContactRequest(),
    @field:NotNull val skillLevel: SkillLevel?,
)

data class MembershipStatusRequest(
    @field:NotNull val membershipStatus: MembershipStatus?,
)

data class LeaderCertificationRequest(
    @field:NotBlank val certificateNumber: String = "",
    @field:NotNull val issueDate: LocalDate?,
    @field:NotNull val expiryDate: LocalDate?,
    @field:NotNull val organizerLevel: TrailDifficulty?,
)

data class IdResponse(val id: UUID)

data class CountResponse(val count: Int)

data class ErrorResponse(val message: String)
