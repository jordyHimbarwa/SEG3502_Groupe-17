package ca.cairn.hms.infrastructure.email

import ca.cairn.hms.application.services.EmailMessage
import ca.cairn.hms.application.services.EmailService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

/**
 * Adaptateur du service de courriel (SMTP). En développement, Docker Compose fournit Mailpit,
 * dont l'interface Web affiche les courriels reçus.
 *
 * Attribut de qualité « services externes indisponibles » : un échec d'envoi est journalisé mais ne fait
 * jamais échouer le cas d'utilisation (l'inscription, l'annulation, etc. restent enregistrées).
 */
@Component
class SmtpEmailService(
    private val mailSender: JavaMailSender,
    @Value("\${cairn.mail.from}") private val from: String,
) : EmailService {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun send(message: EmailMessage) {
        val mail =
            SimpleMailMessage().apply {
                setFrom(from)
                setTo(message.to)
                subject = message.subject
                text = message.body
            }
        try {
            mailSender.send(mail)
        } catch (e: MailException) {
            // Le destinataire n'est pas journalisé (confidentialité).
            logger.warn("Service de courriel indisponible ; courriel « {} » non envoyé : {}", message.subject, e.message)
        }
    }
}
