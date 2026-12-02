package ca.cairn.hms.application.usecases.implementation

import ca.cairn.hms.application.dtos.queries.ListMySignUpsQuery
import ca.cairn.hms.application.dtos.results.MySignUpDto
import ca.cairn.hms.application.services.AuthenticationService
import ca.cairn.hms.application.usecases.ViewMySignUps
import ca.cairn.hms.domain.hike.HikeFacade
import ca.cairn.hms.domain.hike.HikeStatus
import ca.cairn.hms.domain.signup.SignUpFacade
import ca.cairn.hms.domain.signup.SignUpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate

@Service
@Transactional(readOnly = true)
class ViewMySignUpsImpl(
    private val authenticationService: AuthenticationService,
    private val hikeFacade: HikeFacade,
    private val signUpFacade: SignUpFacade,
    private val assembler: DtoAssembler,
    private val clock: Clock,
) : ViewMySignUps {
    override fun listMySignUps(query: ListMySignUpsQuery): List<MySignUpDto> {
        authenticationService.requireAuthenticated(query.hikerId)
        val today = LocalDate.now(clock)
        return signUpFacade.signUpsOf(query.hikerId).map { signUp ->
            val hike = hikeFacade.getHike(signUp.hikeId)
            MySignUpDto(
                signUpId = signUp.id,
                status = signUp.status,
                waitlistPosition = if (signUp.status == SignUpStatus.WAITLISTED) signUpFacade.waitlistPosition(signUp) else null,
                signedUpAt = signUp.signedUpAt,
                cancellable =
                    signUp.isActive && hike.acceptsSignUps() && hike.status != HikeStatus.CLOSED &&
                        !hike.schedule.isDeadlinePassed(today),
                hike = assembler.summary(hike),
            )
        }
    }
}
