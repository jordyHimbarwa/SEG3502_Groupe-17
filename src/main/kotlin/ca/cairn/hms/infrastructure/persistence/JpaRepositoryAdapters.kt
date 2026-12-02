package ca.cairn.hms.infrastructure.persistence

import ca.cairn.hms.domain.hike.Hike
import ca.cairn.hms.domain.hike.HikeRepository
import ca.cairn.hms.domain.hiker.Hiker
import ca.cairn.hms.domain.hiker.HikerRepository
import ca.cairn.hms.domain.signup.SignUp
import ca.cairn.hms.domain.signup.SignUpRepository
import ca.cairn.hms.domain.trail.Trail
import ca.cairn.hms.domain.trail.TrailRepository
import ca.cairn.hms.infrastructure.persistence.Mappers.toDomain
import ca.cairn.hms.infrastructure.persistence.Mappers.toEntity
import org.springframework.stereotype.Repository
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.util.UUID

/*
 * Adaptateurs de persistance : implémentations des interfaces de dépôt du domaine avec JPA/PostgreSQL.
 * Ils remplacent, à l'exécution, les stubs en mémoire des contrats (qui restent dans les sources de test).
 */

@Repository
class JpaHikeRepository(
    private val jpa: HikeJpaRepository,
) : HikeRepository {
    /** Dans une transaction d'écriture, la randonnée est verrouillée jusqu'à la fin de la transaction. */
    override fun findById(id: UUID): Hike? {
        val lock = TransactionSynchronizationManager.isActualTransactionActive() &&
            !TransactionSynchronizationManager.isCurrentTransactionReadOnly()
        val entity = if (lock) jpa.findByIdForUpdate(id) else jpa.findById(id).orElse(null)
        return entity?.toDomain()
    }

    override fun findAll(): List<Hike> = jpa.findAll().map { it.toDomain() }

    override fun save(hike: Hike) {
        jpa.save(hike.toEntity())
    }
}

@Repository
class JpaHikerRepository(
    private val jpa: HikerJpaRepository,
) : HikerRepository {
    override fun findById(id: UUID): Hiker? = jpa.findById(id).orElse(null)?.toDomain()

    override fun findByEmail(email: String): Hiker? = jpa.findByEmailIgnoreCase(email.trim())?.toDomain()

    override fun findAll(): List<Hiker> = jpa.findAll().map { it.toDomain() }

    override fun save(hiker: Hiker) {
        jpa.save(hiker.toEntity())
    }
}

@Repository
class JpaSignUpRepository(
    private val jpa: SignUpJpaRepository,
) : SignUpRepository {
    override fun findById(id: UUID): SignUp? = jpa.findById(id).orElse(null)?.toDomain()

    override fun findByHikeId(hikeId: UUID): List<SignUp> = jpa.findByHikeId(hikeId).map { it.toDomain() }

    override fun findByHikerId(hikerId: UUID): List<SignUp> = jpa.findByHikerId(hikerId).map { it.toDomain() }

    override fun save(signUp: SignUp) {
        jpa.save(signUp.toEntity())
    }
}

@Repository
class JpaTrailRepository(
    private val jpa: TrailJpaRepository,
) : TrailRepository {
    override fun findById(id: String): Trail? = jpa.findById(id).orElse(null)?.toDomain()

    override fun findAll(): List<Trail> = jpa.findAll().map { it.toDomain() }

    override fun save(trail: Trail) {
        jpa.save(trail.toEntity())
    }
}
