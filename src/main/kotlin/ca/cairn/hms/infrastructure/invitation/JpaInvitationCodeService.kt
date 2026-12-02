package ca.cairn.hms.infrastructure.invitation

import ca.cairn.hms.application.services.InvitationCodeService
import ca.cairn.hms.infrastructure.persistence.InvitationCodeJpaRepository
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.LocalDateTime

/** Codes d'invitation émis par le club, conservés en base ; un code ne sert qu'une fois. */
@Component
class JpaInvitationCodeService(
    private val codes: InvitationCodeJpaRepository,
    private val clock: Clock,
) : InvitationCodeService {
    override fun isValid(code: String): Boolean = codes.findById(code.trim()).map { !it.used }.orElse(false)

    override fun markUsed(code: String) {
        codes.findById(code.trim()).ifPresent {
            it.used = true
            it.usedAt = LocalDateTime.now(clock)
            codes.save(it)
        }
    }
}
