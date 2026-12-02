package ca.cairn.hms.infrastructure.events

import ca.cairn.hms.domain.shared.DomainEvent
import ca.cairn.hms.domain.shared.DomainEventEmitter
import ca.cairn.hms.infrastructure.persistence.DomainEventLogEntity
import ca.cairn.hms.infrastructure.persistence.DomainEventLogJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

/**
 * Émetteur d'événements de domaine : consigne chaque événement dans le journal (même transaction que le
 * changement d'état) et le publie sur le bus d'événements de Spring pour d'éventuels abonnés.
 */
@Component
class SpringDomainEventEmitter(
    private val log: DomainEventLogJpaRepository,
    private val publisher: ApplicationEventPublisher,
) : DomainEventEmitter {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun emit(event: DomainEvent) {
        val type = event::class.simpleName ?: "DomainEvent"
        log.save(DomainEventLogEntity(eventType = type, occurredAt = event.occurredAt, payload = event.toString().take(MAX_PAYLOAD)))
        logger.info("Événement de domaine : {}", type)
        publisher.publishEvent(event)
    }

    companion object {
        private const val MAX_PAYLOAD = 4000
    }
}
