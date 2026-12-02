package ca.cairn.hms.application.dtos.queries

import java.util.UUID

data class LogInQuery(
    val email: String,
    val password: String,
)

data class LogOutQuery(
    val userId: UUID,
)

/** Profil d'un randonneur, consulté par lui-même ou par un administrateur. */
data class GetHikerProfileQuery(
    val requesterId: UUID,
    val hikerId: UUID,
)

data class ListHikersQuery(
    val administratorId: UUID,
)
