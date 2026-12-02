package ca.cairn.hms.application.dtos.results

import ca.cairn.hms.domain.hiker.MembershipStatus
import ca.cairn.hms.domain.hiker.SkillLevel
import java.util.UUID

enum class UserRole { HIKER, ORGANIZER, ADMINISTRATOR }

/** Session de l'utilisateur connecté et rôles qui déterminent les fonctionnalités offertes. */
data class SessionDto(
    val userId: UUID,
    val email: String,
    val displayName: String,
    val roles: Set<UserRole>,
    val skillLevel: SkillLevel?,
    val membershipStatus: MembershipStatus?,
)
