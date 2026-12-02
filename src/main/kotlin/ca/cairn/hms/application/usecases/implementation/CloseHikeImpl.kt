package ca.cairn.hms.application.usecases.implementation

import ca.cairn.hms.application.dtos.queries.CloseHikeQuery
import ca.cairn.hms.application.usecases.CloseHike
import ca.cairn.hms.domain.hike.HikeFacade
import ca.cairn.hms.domain.shared.DomainException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

@Service
@Transactional
class CloseHikeImpl(
    private val hikeFacade: HikeFacade,
    private val clock: Clock,
) : CloseHike {
    override fun closeHike(query: CloseHikeQuery) {
        hikeFacade.close(query.hikeId, LocalDateTime.now(clock))
    }

    override fun closeDueHikes(): Int =
        hikeFacade.findHikesDueForClosing(LocalDate.now(clock)).count { hike ->
            try {
                closeHike(CloseHikeQuery(hike.id))
                true
            } catch (_: DomainException) {
                false
            }
        }
}
