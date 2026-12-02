package ca.cairn.hms.application.usecases.implementation

import ca.cairn.hms.application.dtos.queries.LogOutQuery
import ca.cairn.hms.application.services.AuthenticationService
import ca.cairn.hms.application.usecases.LogOut
import org.springframework.stereotype.Service

@Service
class LogOutImpl(
    private val authenticationService: AuthenticationService,
) : LogOut {
    override fun logOut(query: LogOutQuery) {
        authenticationService.requireAuthenticated(query.userId)
        authenticationService.logOut()
    }
}
