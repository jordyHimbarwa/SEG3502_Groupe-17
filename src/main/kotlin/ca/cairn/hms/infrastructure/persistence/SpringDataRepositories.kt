package ca.cairn.hms.infrastructure.persistence

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface HikeJpaRepository : JpaRepository<HikeEntity, UUID> {
    /** Verrou pessimiste : sérialise les inscriptions concurrentes à une même randonnée (dernière place). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HikeEntity h where h.id = :id")
    fun findByIdForUpdate(
        @Param("id") id: UUID,
    ): HikeEntity?
}

interface HikerJpaRepository : JpaRepository<HikerEntity, UUID> {
    fun findByEmailIgnoreCase(email: String): HikerEntity?
}

interface SignUpJpaRepository : JpaRepository<SignUpEntity, UUID> {
    fun findByHikeId(hikeId: UUID): List<SignUpEntity>

    fun findByHikerId(hikerId: UUID): List<SignUpEntity>
}

interface TrailJpaRepository : JpaRepository<TrailEntity, String>

interface UserAccountJpaRepository : JpaRepository<UserAccountEntity, UUID> {
    fun findByEmailIgnoreCase(email: String): UserAccountEntity?
}

interface InvitationCodeJpaRepository : JpaRepository<InvitationCodeEntity, String>

interface DomainEventLogJpaRepository : JpaRepository<DomainEventLogEntity, Long>
