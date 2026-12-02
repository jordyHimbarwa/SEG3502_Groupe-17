package ca.cairn.hms.infrastructure.web

import ca.cairn.hms.application.dtos.queries.CancelHikeQuery
import ca.cairn.hms.application.dtos.queries.CancelSignUpQuery
import ca.cairn.hms.application.dtos.queries.CloseHikeQuery
import ca.cairn.hms.application.dtos.queries.CreateHikeQuery
import ca.cairn.hms.application.dtos.queries.GetHikeDetailsQuery
import ca.cairn.hms.application.dtos.queries.GetHikerProfileQuery
import ca.cairn.hms.application.dtos.queries.ListHikersQuery
import ca.cairn.hms.application.dtos.queries.ListHikesForSkillLevelQuery
import ca.cairn.hms.application.dtos.queries.ListManagedHikesQuery
import ca.cairn.hms.application.dtos.queries.ListMySignUpsQuery
import ca.cairn.hms.application.dtos.queries.ListTrailsQuery
import ca.cairn.hms.application.dtos.queries.LogInQuery
import ca.cairn.hms.application.dtos.queries.LogOutQuery
import ca.cairn.hms.application.dtos.queries.RecordLeaderCertificationQuery
import ca.cairn.hms.application.dtos.queries.RegisterHikerQuery
import ca.cairn.hms.application.dtos.queries.SearchOpenHikesQuery
import ca.cairn.hms.application.dtos.queries.SendHikeReminderQuery
import ca.cairn.hms.application.dtos.queries.SignUpForHikeQuery
import ca.cairn.hms.application.dtos.queries.TrailUsageReportQuery
import ca.cairn.hms.application.dtos.queries.UpdateHikerInformationQuery
import ca.cairn.hms.application.dtos.queries.UpdateMembershipStatusQuery
import ca.cairn.hms.application.dtos.results.HikeDetailsDto
import ca.cairn.hms.application.dtos.results.HikeSummaryDto
import ca.cairn.hms.application.dtos.results.HikerProfileDto
import ca.cairn.hms.application.dtos.results.MySignUpDto
import ca.cairn.hms.application.dtos.results.SessionDto
import ca.cairn.hms.application.dtos.results.SignUpResultDto
import ca.cairn.hms.application.dtos.results.TrailDto
import ca.cairn.hms.application.dtos.results.TrailUsageReportDto
import ca.cairn.hms.application.usecases.BrowseHikes
import ca.cairn.hms.application.usecases.CancelHike
import ca.cairn.hms.application.usecases.CancelSignUp
import ca.cairn.hms.application.usecases.CloseHike
import ca.cairn.hms.application.usecases.CreateHike
import ca.cairn.hms.application.usecases.GenerateTrailUsageReport
import ca.cairn.hms.application.usecases.LogIn
import ca.cairn.hms.application.usecases.LogOut
import ca.cairn.hms.application.usecases.RegisterHiker
import ca.cairn.hms.application.usecases.SendHikeReminder
import ca.cairn.hms.application.usecases.SignUpForHike
import ca.cairn.hms.application.usecases.UpdateHiker
import ca.cairn.hms.application.usecases.ViewMySignUps
import ca.cairn.hms.domain.shared.UnauthenticatedException
import ca.cairn.hms.domain.trail.TrailDifficulty
import ca.cairn.hms.infrastructure.security.CairnUserPrincipal
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Duration
import java.time.LocalDate
import java.util.UUID

/*
 * Adaptateurs Web (API REST). Chaque contrôleur ne fait qu'appeler une commande de l'application :
 * il n'accède jamais aux dépôts ni aux façades du domaine.
 */

private fun CairnUserPrincipal?.requireId(): UUID = this?.id ?: throw UnauthenticatedException()

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val logIn: LogIn,
    private val logOut: LogOut,
) {
    /** Session courante, ou 204 pour un visiteur. Cet appel dépose aussi le cookie XSRF-TOKEN. */
    @GetMapping("/session")
    fun session(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): ResponseEntity<SessionDto> = user?.let { ResponseEntity.ok(logIn.currentSession(it.id)) } ?: ResponseEntity.noContent().build()

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LogInRequest,
    ): SessionDto = logIn.logIn(LogInQuery(request.email, request.password))

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ) = logOut.logOut(LogOutQuery(user.requireId()))
}

@RestController
@RequestMapping("/api/hikes")
class HikeController(
    private val browseHikes: BrowseHikes,
    private val createHike: CreateHike,
    private val signUpForHike: SignUpForHike,
    private val cancelHike: CancelHike,
) {
    /** Randonnées ouvertes ; les critères facultatifs se combinent. Accessible aux visiteurs. */
    @GetMapping
    fun search(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) difficulty: TrailDifficulty?,
    ): List<HikeSummaryDto> =
        if (trailName.isNullOrBlank() && date == null && difficulty == null) {
            browseHikes.listOpenHikes()
        } else {
            browseHikes.searchOpenHikes(SearchOpenHikesQuery(trailName, date, difficulty))
        }

    @GetMapping("/{hikeId}")
    fun details(
        @PathVariable hikeId: UUID,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): HikeDetailsDto = browseHikes.getHikeDetails(GetHikeDetailsQuery(user?.id, hikeId))

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @Valid @RequestBody request: CreateHikeRequest,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): IdResponse =
        IdResponse(
            createHike.createHike(
                CreateHikeQuery(
                    organizerId = user.requireId(),
                    title = request.title.trim(),
                    description = request.description.trim(),
                    trailId = request.trailId,
                    startDateTime = request.startDateTime!!,
                    expectedDuration = Duration.ofMinutes(request.expectedDurationMinutes),
                    signUpDeadline = request.signUpDeadline!!,
                    capacity = request.capacity,
                    meetingPoint = request.meetingPoint?.toDto(),
                ),
            ),
        )

    @PostMapping("/{hikeId}/sign-ups")
    @ResponseStatus(HttpStatus.CREATED)
    fun signUp(
        @PathVariable hikeId: UUID,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): SignUpResultDto = signUpForHike.signUpForHike(SignUpForHikeQuery(user.requireId(), hikeId))

    @PostMapping("/{hikeId}/cancellation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(
        @PathVariable hikeId: UUID,
        @Valid @RequestBody request: CancelHikeRequest,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ) = cancelHike.cancelHike(CancelHikeQuery(user.requireId(), hikeId, request.reason.trim()))
}

@RestController
@RequestMapping("/api/hikers")
class RegistrationController(
    private val registerHiker: RegisterHiker,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun register(
        @Valid @RequestBody request: RegisterHikerRequest,
    ): IdResponse =
        IdResponse(
            registerHiker.registerHiker(
                RegisterHikerQuery(
                    invitationCode = request.invitationCode.trim(),
                    email = request.email,
                    password = request.password,
                    firstName = request.firstName.trim(),
                    lastName = request.lastName.trim(),
                    phoneNumber = request.phoneNumber.trim(),
                    homeAddress = request.homeAddress.trim(),
                    dateOfBirth = request.dateOfBirth!!,
                    emergencyContact = request.emergencyContact.toDto(),
                    skillLevel = request.skillLevel!!,
                    waiverAccepted = request.waiverAccepted,
                    legalGuardianName = request.legalGuardianName?.trim(),
                ),
            ),
        )
}

/** Fonctionnalités du randonneur connecté (et de l'organisateur). */
@RestController
@RequestMapping("/api/me")
class MyAccountController(
    private val browseHikes: BrowseHikes,
    private val viewMySignUps: ViewMySignUps,
    private val cancelSignUp: CancelSignUp,
    private val updateHiker: UpdateHiker,
    private val cancelHike: CancelHike,
    private val createHike: CreateHike,
) {
    @GetMapping("/recommended-hikes")
    fun recommendedHikes(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): List<HikeSummaryDto> = browseHikes.listHikesForSkillLevel(ListHikesForSkillLevelQuery(user.requireId()))

    @GetMapping("/sign-ups")
    fun mySignUps(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): List<MySignUpDto> = viewMySignUps.listMySignUps(ListMySignUpsQuery(user.requireId()))

    @DeleteMapping("/sign-ups/{signUpId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancelMySignUp(
        @PathVariable signUpId: UUID,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ) = cancelSignUp.cancelSignUp(CancelSignUpQuery(user.requireId(), signUpId))

    @GetMapping("/profile")
    fun profile(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): HikerProfileDto = user.requireId().let { updateHiker.getHikerProfile(GetHikerProfileQuery(it, it)) }

    @PutMapping("/profile")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateProfile(
        @Valid @RequestBody request: UpdateProfileRequest,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ) {
        val id = user.requireId()
        updateHiker.updateHikerInformation(
            UpdateHikerInformationQuery(
                requesterId = id,
                hikerId = id,
                firstName = request.firstName.trim(),
                lastName = request.lastName.trim(),
                phoneNumber = request.phoneNumber.trim(),
                homeAddress = request.homeAddress.trim(),
                emergencyContact = request.emergencyContact.toDto(),
                skillLevel = request.skillLevel!!,
            ),
        )
    }

    /** Randonnées gérées par l'organisateur (toutes pour un administrateur). */
    @GetMapping("/managed-hikes")
    fun managedHikes(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): List<HikeSummaryDto> = cancelHike.listManagedHikes(ListManagedHikesQuery(user.requireId()))

    /** Sentiers de la CCN proposés à l'organisateur pour créer une randonnée. */
    @GetMapping("/trails")
    fun trails(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): List<TrailDto> = createHike.listTrails(ListTrailsQuery(user.requireId()))
}

/** Fonctionnalités réservées aux administrateurs (rôle vérifié par Spring Security et par les commandes). */
@RestController
@RequestMapping("/api/admin")
class AdministrationController(
    private val updateHiker: UpdateHiker,
    private val generateTrailUsageReport: GenerateTrailUsageReport,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
) {
    @GetMapping("/hikers")
    fun hikers(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): List<HikerProfileDto> = updateHiker.listHikers(ListHikersQuery(user.requireId()))

    @PutMapping("/hikers/{hikerId}/membership-status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun membershipStatus(
        @PathVariable hikerId: UUID,
        @Valid @RequestBody request: MembershipStatusRequest,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ) = updateHiker.updateMembershipStatus(UpdateMembershipStatusQuery(user.requireId(), hikerId, request.membershipStatus!!))

    @PutMapping("/hikers/{hikerId}/leader-certification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun leaderCertification(
        @PathVariable hikerId: UUID,
        @Valid @RequestBody request: LeaderCertificationRequest,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ) = updateHiker.recordLeaderCertification(
        RecordLeaderCertificationQuery(
            administratorId = user.requireId(),
            hikerId = hikerId,
            certificateNumber = request.certificateNumber.trim(),
            issueDate = request.issueDate!!,
            expiryDate = request.expiryDate!!,
            organizerLevel = request.organizerLevel!!,
        ),
    )

    @GetMapping("/trails")
    fun trails(
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): List<TrailDto> = generateTrailUsageReport.listTrails(ListTrailsQuery(user.requireId()))

    @GetMapping("/reports/trail-usage")
    fun trailUsageReport(
        @RequestParam trailId: String,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate,
        @AuthenticationPrincipal user: CairnUserPrincipal?,
    ): TrailUsageReportDto =
        generateTrailUsageReport.generateTrailUsageReport(TrailUsageReportQuery(user.requireId(), trailId, startDate, endDate))

    // ------------------------------------------------------------------
    // Déclenchement manuel des tâches de l'ordonnanceur (tests et démonstration).

    @PostMapping("/scheduler/close-due-hikes")
    fun closeDueHikes(): CountResponse = CountResponse(closeHike.closeDueHikes())

    @PostMapping("/scheduler/send-due-reminders")
    fun sendDueReminders(): CountResponse = CountResponse(sendHikeReminder.sendDueReminders())

    @PostMapping("/hikes/{hikeId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun close(
        @PathVariable hikeId: UUID,
    ) = closeHike.closeHike(CloseHikeQuery(hikeId))

    @PostMapping("/hikes/{hikeId}/send-reminder")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun sendReminder(
        @PathVariable hikeId: UUID,
    ) = sendHikeReminder.sendHikeReminder(SendHikeReminderQuery(hikeId))
}
