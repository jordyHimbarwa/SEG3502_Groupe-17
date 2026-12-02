package ca.cairn.hms.infrastructure.persistence

import ca.cairn.hms.domain.hike.HikeStatus
import ca.cairn.hms.domain.hiker.MembershipStatus
import ca.cairn.hms.domain.hiker.SkillLevel
import ca.cairn.hms.domain.signup.SignUpStatus
import ca.cairn.hms.domain.trail.TrailDifficulty
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/*
 * Modèle de persistance. Il est distinct du modèle du domaine : les adaptateurs de dépôt traduisent
 * l'un vers l'autre, de sorte que le domaine reste indépendant de JPA.
 */

@Entity
@Table(name = "hikers")
class HikerEntity(
    @Id var id: UUID,
    @Column(nullable = false, unique = true) var email: String,
    @Convert(converter = EncryptedStringConverter::class) @Column(nullable = false, length = 512) var firstName: String,
    @Convert(converter = EncryptedStringConverter::class) @Column(nullable = false, length = 512) var lastName: String,
    @Convert(converter = EncryptedStringConverter::class) @Column(nullable = false, length = 512) var phoneNumber: String,
    @Convert(converter = EncryptedStringConverter::class) @Column(nullable = false, length = 1024) var homeAddress: String,
    @Convert(converter = EncryptedStringConverter::class) @Column(nullable = false, length = 512) var dateOfBirth: String,
    @Convert(converter = EncryptedStringConverter::class) @Column(nullable = false, length = 512) var emergencyContactName: String,
    @Convert(converter = EncryptedStringConverter::class) @Column(nullable = false, length = 512) var emergencyContactPhone: String,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var skillLevel: SkillLevel,
    @Column(nullable = false) var waiverAcceptedOn: LocalDate,
    @Convert(converter = EncryptedStringConverter::class) @Column(length = 512) var legalGuardianName: String?,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var membershipStatus: MembershipStatus,
    var certificateNumber: String?,
    var certificateIssueDate: LocalDate?,
    var certificateExpiryDate: LocalDate?,
    @Enumerated(EnumType.STRING) var organizerLevel: TrailDifficulty?,
)

@Embeddable
class StatusChangeEmbeddable(
    @Enumerated(EnumType.STRING) @Column(nullable = false) var status: HikeStatus,
    /** USER ou SYSTEM. */
    @Column(nullable = false) var actorType: String,
    var actorId: UUID?,
    @Column(nullable = false) var changedAt: LocalDateTime,
)

@Entity
@Table(name = "hikes", indexes = [Index(columnList = "trailId"), Index(columnList = "organizerId")])
class HikeEntity(
    @Id var id: UUID,
    @Column(nullable = false) var organizerId: UUID,
    @Column(nullable = false) var trailId: String,
    @Column(nullable = false) var title: String,
    @Column(nullable = false, length = 4000) var description: String,
    @Column(nullable = false) var startDateTime: LocalDateTime,
    @Column(nullable = false) var expectedDurationMinutes: Long,
    @Column(nullable = false) var signUpDeadline: LocalDate,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var difficulty: TrailDifficulty,
    @Column(nullable = false) var capacity: Int,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var status: HikeStatus,
    @Column(length = 2000) var cancellationReason: String?,
    var meetingLatitude: Double?,
    var meetingLongitude: Double?,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "hike_status_history", joinColumns = [JoinColumn(name = "hike_id")])
    @OrderColumn(name = "position")
    var statusHistory: MutableList<StatusChangeEmbeddable> = mutableListOf(),
)

@Entity
@Table(name = "sign_ups", indexes = [Index(columnList = "hikeId"), Index(columnList = "hikerId")])
class SignUpEntity(
    @Id var id: UUID,
    @Column(nullable = false) var hikeId: UUID,
    @Column(nullable = false) var hikerId: UUID,
    @Column(nullable = false) var signedUpAt: LocalDateTime,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var status: SignUpStatus,
)

/** Copie locale d'un sentier de la CCN. */
@Entity
@Table(name = "trails")
class TrailEntity(
    @Id var id: String,
    @Column(nullable = false) var name: String,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var difficulty: TrailDifficulty,
    /** Bornes de la saison d'ouverture, au format MM-JJ. */
    @Column(nullable = false) var seasonStart: String,
    @Column(nullable = false) var seasonEnd: String,
    @Column(nullable = false) var hikingAllowed: Boolean,
    @Column(nullable = false) var startPoint: String,
    var startLatitude: Double?,
    var startLongitude: Double?,
    /** Tracé en JSON : [[[lat, lon], ...], ...]. */
    @Column(columnDefinition = "text") var routeJson: String?,
)

/** Compte d'authentification : courriel, mot de passe haché (BCrypt) et rôle administrateur. */
@Entity
@Table(name = "user_accounts")
class UserAccountEntity(
    @Id var id: UUID,
    @Column(nullable = false, unique = true) var email: String,
    @Column(nullable = false) var passwordHash: String,
    @Column(nullable = false) var administrator: Boolean,
)

@Entity
@Table(name = "invitation_codes")
class InvitationCodeEntity(
    @Id var code: String,
    @Column(nullable = false) var used: Boolean = false,
    var usedAt: LocalDateTime? = null,
)

/** Journal des événements de domaine émis (traçabilité des changements d'état). */
@Entity
@Table(name = "domain_event_log")
class DomainEventLogEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(nullable = false) var eventType: String,
    @Column(nullable = false) var occurredAt: LocalDateTime,
    @Column(nullable = false, length = 4000) var payload: String,
)
