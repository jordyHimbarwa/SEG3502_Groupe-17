package ca.cairn.hms.infrastructure.scheduling

import ca.cairn.hms.application.usecases.CloseHike
import ca.cairn.hms.application.usecases.SendHikeReminder
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Configuration
@EnableScheduling
class SchedulingConfiguration

/**
 * Ordonnanceur : déclenche les cas d'utilisation du système (acteur « Système »).
 * Les mêmes commandes peuvent être déclenchées manuellement par un administrateur
 * (page Administration → Tâches planifiées) pour les tests et la démonstration.
 */
@Component
class HikeScheduler(
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** Chaque nuit : fermeture des randonnées dont la date limite d'inscription est atteinte. */
    @Scheduled(cron = "\${cairn.scheduler.close-cron}", zone = "America/Toronto")
    fun closeDueHikes() {
        logger.info("Ordonnanceur : {} randonnée(s) fermée(s)", closeHike.closeDueHikes())
    }

    /** Chaque matin : rappels des randonnées du lendemain. */
    @Scheduled(cron = "\${cairn.scheduler.reminder-cron}", zone = "America/Toronto")
    fun sendReminders() {
        logger.info("Ordonnanceur : rappels envoyés pour {} randonnée(s)", sendHikeReminder.sendDueReminders())
    }
}
