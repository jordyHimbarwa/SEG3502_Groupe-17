package ca.cairn.hms.application.usecases.implementation

import ca.cairn.hms.application.dtos.queries.LogInQuery
import ca.cairn.hms.application.dtos.results.SessionDto
import ca.cairn.hms.application.dtos.results.UserRole
import ca.cairn.hms.application.services.AuthenticationService
import ca.cairn.hms.application.usecases.LogIn
import ca.cairn.hms.domain.hiker.HikerFacade
import ca.cairn.hms.domain.shared.UnauthenticatedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional(readOnly = true)
class LogInImpl(
    private val authenticationService: AuthenticationService,
    private val hikerFacade: HikerFacade,
) : LogIn {
    override fun logIn(query: LogInQuery): SessionDto {
        // Message générique : on ne précise pas lequel des identifiants est erroné.
        if (query.email.isBlank() || query.password.isBlank()) throw UnauthenticatedException(INVALID_CREDENTIALS)
        val userId = authenticationService.logIn(query.email.trim().lowercase(), query.password)
        return sessionOf(userId)
    }

    override fun currentSession(userId: UUID): SessionDto {
        authenticationService.requireAuthenticated(userId)
        return sessionOf(userId)
    }

    /** Rôles : randonneur s'il a un profil, organisateur s'il détient une certification, administrateur selon son compte. */
    private fun sessionOf(userId: UUID): SessionDto {
        val hiker = hikerFacade.findHiker(userId)
        val roles =
            buildSet {
                if (hiker != null) add(UserRole.HIKER)
                if (hiker?.isOrganizer == true) add(UserRole.ORGANIZER)
                if (authenticationService.isAdministrator(userId)) add(UserRole.ADMINISTRATOR)
            }
        val email = hiker?.email ?: authenticationService.emailOf(userId).orEmpty()
        return SessionDto(
            userId = userId,
            email = email,
            displayName = hiker?.fullName ?: email,
            roles = roles,
            skillLevel = hiker?.skillLevel,
            membershipStatus = hiker?.membershipStatus,
        )
    }

    companion object {
        const val INVALID_CREDENTIALS = "identifiants invalides"
    }
}
