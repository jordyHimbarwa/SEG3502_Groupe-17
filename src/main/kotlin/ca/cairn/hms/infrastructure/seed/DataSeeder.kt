package ca.cairn.hms.infrastructure.seed

import ca.cairn.hms.application.services.CcnServiceUnavailableException
import ca.cairn.hms.domain.hike.Hike
import ca.cairn.hms.domain.hike.HikeRepository
import ca.cairn.hms.domain.hike.HikeSchedule
import ca.cairn.hms.domain.hike.HikeStatus
import ca.cairn.hms.domain.hike.StatusChange
import ca.cairn.hms.domain.hiker.EmergencyContact
import ca.cairn.hms.domain.hiker.Hiker
import ca.cairn.hms.domain.hiker.HikerRepository
import ca.cairn.hms.domain.hiker.LeaderCertification
import ca.cairn.hms.domain.hiker.MembershipStatus
import ca.cairn.hms.domain.hiker.PersonalInformation
import ca.cairn.hms.domain.hiker.SkillLevel
import ca.cairn.hms.domain.hiker.Waiver
import ca.cairn.hms.domain.shared.Actor
import ca.cairn.hms.domain.signup.SignUp
import ca.cairn.hms.domain.signup.SignUpRepository
import ca.cairn.hms.domain.signup.SignUpStatus
import ca.cairn.hms.domain.trail.Trail
import ca.cairn.hms.domain.trail.TrailDifficulty
import ca.cairn.hms.domain.trail.TrailRepository
import ca.cairn.hms.infrastructure.ccn.NccOpenDataTrailService
import ca.cairn.hms.infrastructure.persistence.InvitationCodeEntity
import ca.cairn.hms.infrastructure.persistence.InvitationCodeJpaRepository
import ca.cairn.hms.infrastructure.persistence.UserAccountEntity
import ca.cairn.hms.infrastructure.persistence.UserAccountJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Amorçage de la base au démarrage (infrastructure seulement, hors des cas d'utilisation) :
 * 1. réplication de la copie locale des sentiers de la CCN (API, sinon instantané inclus) ;
 * 2. si la base est vide et `cairn.seed.demo-data` est vrai : comptes de test, codes d'invitation
 *    et randonnées de démonstration, datées par rapport au jour du démarrage.
 */
@Component
class DataSeeder(
    private val ccn: NccOpenDataTrailService,
    private val trails: TrailRepository,
    private val hikers: HikerRepository,
    private val hikes: HikeRepository,
    private val signUps: SignUpRepository,
    private val accounts: UserAccountJpaRepository,
    private val invitationCodes: InvitationCodeJpaRepository,
    private val passwordEncoder: PasswordEncoder,
    private val clock: Clock,
    @Value("\${cairn.seed.demo-data:true}") private val seedDemoData: Boolean,
) : ApplicationRunner {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional
    override fun run(args: ApplicationArguments) {
        replicateTrails()
        if (seedDemoData && accounts.count() == 0L) seedDemoData()
    }

    private fun replicateTrails() {
        if (trails.findAll().isNotEmpty()) return
        val source =
            try {
                ccn.listTrails().also { logger.info("Copie locale des sentiers répliquée depuis l'API de la CCN") }
            } catch (_: CcnServiceUnavailableException) {
                ccn.snapshot().also { logger.info("CCN injoignable : copie locale répliquée depuis l'instantané inclus") }
            }
        source.forEach(trails::save)
        logger.info("{} sentiers de la CCN dans la copie locale", source.size)
    }

    // ------------------------------------------------------------------ données de démonstration

    private fun seedDemoData() {
        val today = LocalDate.now(clock)

        account(ADMIN_EMAIL, ADMIN_PASSWORD, administrator = true)
        val organizer =
            hiker(
                ORGANIZER_EMAIL, "Olivia", "Tremblay", SkillLevel.EXPERT,
                certification = LeaderCertification("CHR-2026-001", LocalDate.of(2026, 1, 15), LocalDate.of(2028, 12, 31), TrailDifficulty.VERY_DIFFICULT),
            )
        val hiker = hiker(HIKER_EMAIL, "Rémi", "Gagnon", SkillLevel.INTERMEDIATE)
        val beginner = hiker("debutant@cairn.ca", "Béatrice", "Roy", SkillLevel.BEGINNER)
        val expert = hiker("expert@cairn.ca", "Xavier", "Côté", SkillLevel.EXPERT)
        hiker("suspendu@cairn.ca", "Sam", "Lavoie", SkillLevel.INTERMEDIATE, MembershipStatus.SUSPENDED)
        INVITATION_CODES.forEach { invitationCodes.save(InvitationCodeEntity(it)) }

        val easy = pickTrail(today.plusDays(1), TrailDifficulty.EASY, "Lauriault", "Sentier des Pionniers", "Pionniers", "Sentier de la Sucrerie")
        val easy2 = pickTrail(today.plusDays(10), TrailDifficulty.EASY, "Pionniers", "Chemin Pine", "Sentier du Ruisseau-Leamy", "Lauriault")
        val hard = pickTrail(today.plusDays(14), TrailDifficulty.DIFFICULT, "Colline Booth", "Huron", "Macdonald", "Decouverte")
        val veryHard = pickTrail(today.plusDays(21), TrailDifficulty.VERY_DIFFICULT, "Western", "Des Loups", "Skyline / Horizon")

        // Randonnée de demain, date limite atteinte : sert à démontrer Fermer une randonnée et Envoyer un rappel.
        hike("Balade du lendemain à $NAME", easy, organizer, today.plusDays(1).atTime(9, 0), 180, today, 10, HikeStatus.OPEN)
            .also { signUp(it, hiker, SignUpStatus.CONFIRMED); signUp(it, beginner, SignUpStatus.CONFIRMED) }
        hike("Découverte du parc — $NAME", easy2, organizer, today.plusDays(10).atTime(8, 30), 150, today.plusDays(5), 12, HikeStatus.OPEN)
            .also { signUp(it, beginner, SignUpStatus.CONFIRMED) }
        hike("Traversée des crêtes — $NAME", hard, organizer, today.plusDays(14).atTime(9, 0), 240, today.plusDays(7), 8, HikeStatus.OPEN)
        // Randonnée complète (2 places) : sert à démontrer la liste d'attente et la promotion.
        hike("Petit groupe complet — $NAME", easy2, organizer, today.plusDays(7).atTime(10, 0), 120, today.plusDays(3), 2, HikeStatus.FULL)
            .also { signUp(it, beginner, SignUpStatus.CONFIRMED); signUp(it, expert, SignUpStatus.CONFIRMED) }
        hike("Défi expert — $NAME", veryHard, organizer, today.plusDays(21).atTime(7, 30), 360, today.plusDays(14), 6, HikeStatus.OPEN)
        // Historique pour le rapport d'utilisation des sentiers.
        hike("Sortie d'automne — $NAME", easy, organizer, today.minusDays(20).atTime(9, 0), 180, today.minusDays(25), 10, HikeStatus.CLOSED)
            .also { signUp(it, hiker, SignUpStatus.CONFIRMED); signUp(it, beginner, SignUpStatus.CONFIRMED); signUp(it, expert, SignUpStatus.CONFIRMED) }
        hike("Sortie annulée — $NAME", easy, organizer, today.minusDays(10).atTime(9, 0), 180, today.minusDays(14), 10, HikeStatus.CANCELLED)

        logger.info("Données de démonstration créées ({} randonnées)", hikes.findAll().size)
    }

    private fun account(
        email: String,
        password: String,
        id: UUID = UUID.randomUUID(),
        administrator: Boolean = false,
    ) = accounts.save(UserAccountEntity(id, email, passwordEncoder.encode(password), administrator))

    @Suppress("LongParameterList")
    private fun hiker(
        email: String,
        firstName: String,
        lastName: String,
        skillLevel: SkillLevel,
        membership: MembershipStatus = MembershipStatus.ACTIVE,
        certification: LeaderCertification? = null,
    ): Hiker {
        val hiker =
            Hiker(
                id = UUID.randomUUID(),
                email = email,
                personalInformation = PersonalInformation(firstName, lastName, "613-555-0100", "1 rue Principale, Gatineau (QC)"),
                dateOfBirth = LocalDate.of(1995, 5, 20),
                emergencyContact = EmergencyContact("Contact de $firstName", "613-555-0199"),
                skillLevel = skillLevel,
                waiver = Waiver(LocalDate.now(clock)),
                membershipStatus = membership,
                leaderCertification = certification,
            )
        hikers.save(hiker)
        account(email, if (email == ORGANIZER_EMAIL) ORGANIZER_PASSWORD else HIKER_PASSWORD, hiker.id)
        return hiker
    }

    @Suppress("LongParameterList")
    private fun hike(
        title: String,
        trail: Trail,
        organizer: Hiker,
        start: LocalDateTime,
        durationMinutes: Long,
        deadline: LocalDate,
        capacity: Int,
        status: HikeStatus,
    ): Hike {
        val created = LocalDateTime.now(clock).minusDays(30)
        val history = mutableListOf(StatusChange(HikeStatus.OPEN, Actor.User(organizer.id), created))
        if (status != HikeStatus.OPEN) {
            val by = if (status == HikeStatus.CANCELLED || status == HikeStatus.FULL) Actor.User(organizer.id) else Actor.System
            history += StatusChange(status, by, created.plusDays(1))
        }
        val hike =
            Hike(
                id = UUID.randomUUID(),
                organizerId = organizer.id,
                trailId = trail.id,
                title = title.replace(NAME, trail.name),
                description = "Randonnée de groupe sur le sentier ${trail.name}, au parc de la Gatineau. " +
                    "Apportez de l'eau, une collation et des vêtements adaptés à la météo.",
                schedule = HikeSchedule(start, Duration.ofMinutes(durationMinutes), deadline),
                difficulty = trail.difficulty,
                capacity = capacity,
                status = status,
                statusHistory = history,
                cancellationReason = if (status == HikeStatus.CANCELLED) "Sentier glacé, sécurité des participants" else null,
                meetingPoint = trail.startLocation,
            )
        hikes.save(hike)
        return hike
    }

    private fun signUp(
        hike: Hike,
        hiker: Hiker,
        status: SignUpStatus,
    ) = signUps.save(SignUp(UUID.randomUUID(), hike.id, hiker.id, LocalDateTime.now(clock).minusDays(2).plusMinutes(signUpCounter++), status))

    private var signUpCounter = 0L

    /** Premier sentier préféré ouvert à cette date, sinon n'importe quel sentier permis de la difficulté voulue. */
    private fun pickTrail(
        date: LocalDate,
        difficulty: TrailDifficulty,
        vararg preferred: String,
    ): Trail {
        val usable = trails.findAll().filter { it.hikingAllowed && it.isOpenOn(date) }
        return preferred.firstNotNullOfOrNull { name -> usable.find { it.name == name && it.difficulty == difficulty } }
            ?: usable.firstOrNull { it.difficulty == difficulty && it.route.isNotEmpty() }
            ?: usable.first()
    }

    companion object {
        private const val NAME = "{sentier}"
        const val ADMIN_EMAIL = "admin@cairn.ca"
        const val ADMIN_PASSWORD = "Admin2026!"
        const val ORGANIZER_EMAIL = "organisateur@cairn.ca"
        const val ORGANIZER_PASSWORD = "Orga2026!"
        const val HIKER_EMAIL = "randonneur@cairn.ca"
        const val HIKER_PASSWORD = "Rando2026!"
        val INVITATION_CODES = listOf("CAIRN-2026-0001", "CAIRN-2026-0002", "CAIRN-2026-0003", "CAIRN-2026-0004", "CAIRN-2026-0005")
    }
}
