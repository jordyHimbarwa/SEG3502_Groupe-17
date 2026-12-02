package ca.cairn.hms.application.usecases.implementation

import ca.cairn.hms.application.dtos.queries.GetHikeDetailsQuery
import ca.cairn.hms.application.dtos.queries.ListHikesForSkillLevelQuery
import ca.cairn.hms.application.dtos.queries.SearchOpenHikesQuery
import ca.cairn.hms.application.dtos.results.HikeDetailsDto
import ca.cairn.hms.application.dtos.results.HikeSummaryDto
import ca.cairn.hms.application.services.AuthenticationService
import ca.cairn.hms.application.usecases.BrowseHikes
import ca.cairn.hms.domain.hike.HikeFacade
import ca.cairn.hms.domain.hike.HikeStatus
import ca.cairn.hms.domain.hiker.HikerFacade
import ca.cairn.hms.domain.shared.EntityNotFoundException
import ca.cairn.hms.domain.signup.SignUpFacade
import ca.cairn.hms.domain.trail.TrailFacade
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class BrowseHikesImpl(
    private val authenticationService: AuthenticationService,
    private val hikeFacade: HikeFacade,
    private val hikerFacade: HikerFacade,
    private val signUpFacade: SignUpFacade,
    private val trailFacade: TrailFacade,
    private val assembler: DtoAssembler,
) : BrowseHikes {
    override fun listOpenHikes(): List<HikeSummaryDto> = hikeFacade.findOpenHikes().map(assembler::summary)

    override fun searchOpenHikes(query: SearchOpenHikesQuery): List<HikeSummaryDto> =
        hikeFacade.findOpenHikes()
            .map(assembler::summary)
            .filter { query.trailName.isNullOrBlank() || it.trailName.contains(query.trailName.trim(), ignoreCase = true) }
            .filter { query.date == null || it.startDateTime.toLocalDate() == query.date }
            .filter { query.difficulty == null || it.difficulty == query.difficulty }

    override fun listHikesForSkillLevel(query: ListHikesForSkillLevelQuery): List<HikeSummaryDto> {
        authenticationService.requireAuthenticated(query.hikerId)
        val hiker = hikerFacade.getHiker(query.hikerId)
        return hikeFacade.findOpenHikes()
            .filter { hiker.skillLevel.canJoin(it.difficulty) }
            .map(assembler::summary)
    }

    override fun getHikeDetails(query: GetHikeDetailsQuery): HikeDetailsDto {
        val requester = query.requesterId?.takeIf(authenticationService::isAuthenticated)
        val hike = hikeFacade.getHike(query.hikeId)
        // Seule la consultation des randonnées ouvertes est permise sans connexion.
        if (requester == null && hike.status != HikeStatus.OPEN) throw EntityNotFoundException("randonnée introuvable")

        val mySignUp = requester?.let { id -> signUpFacade.signUpsOf(id).firstOrNull { it.hikeId == hike.id && it.isActive } }
        return HikeDetailsDto(
            summary = assembler.summary(hike),
            trail = trailFacade.findLocalTrail(hike.trailId)?.let(assembler::trail),
            cancellationReason = hike.cancellationReason,
            mySignUpId = mySignUp?.id,
            mySignUpStatus = mySignUp?.status,
            myWaitlistPosition = mySignUp?.let(signUpFacade::waitlistPosition),
        )
    }
}
