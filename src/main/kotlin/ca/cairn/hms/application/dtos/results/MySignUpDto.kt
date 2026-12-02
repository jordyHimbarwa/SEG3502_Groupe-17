package ca.cairn.hms.application.dtos.results

import ca.cairn.hms.domain.signup.SignUpStatus
import java.time.LocalDateTime
import java.util.UUID

/** Inscription du randonneur connecté, avec la randonnée concernée. */
data class MySignUpDto(
    val signUpId: UUID,
    val status: SignUpStatus,
    val waitlistPosition: Int?,
    val signedUpAt: LocalDateTime,
    /** Vrai tant que l'inscription est active et que la date limite d'inscription n'est pas passée. */
    val cancellable: Boolean,
    val hike: HikeSummaryDto,
)
