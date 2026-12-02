package ca.cairn.hms.infrastructure.web

import ca.cairn.hms.domain.shared.BusinessRuleViolationException
import ca.cairn.hms.domain.shared.EntityNotFoundException
import ca.cairn.hms.domain.shared.UnauthenticatedException
import ca.cairn.hms.domain.shared.UnauthorizedException
import org.slf4j.LoggerFactory
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

/** Traduit les exceptions du domaine en réponses HTTP ; les détails techniques ne sont jamais exposés. */
@RestControllerAdvice
class ApiExceptionHandler {
    private val logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(BusinessRuleViolationException::class)
    fun businessRule(e: BusinessRuleViolationException) = error(HttpStatus.UNPROCESSABLE_ENTITY, e.reason)

    @ExceptionHandler(UnauthenticatedException::class)
    fun unauthenticated(e: UnauthenticatedException) = error(HttpStatus.UNAUTHORIZED, e.message ?: "défaut d'authentification")

    @ExceptionHandler(UnauthorizedException::class)
    fun unauthorized(e: UnauthorizedException) = error(HttpStatus.FORBIDDEN, e.message ?: "défaut d'autorisation")

    @ExceptionHandler(EntityNotFoundException::class)
    fun notFound(e: EntityNotFoundException) = error(HttpStatus.NOT_FOUND, e.message ?: "introuvable")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun invalid(e: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val custom = e.bindingResult.fieldErrors.mapNotNull { it.defaultMessage }.firstOrNull { it.contains("mot de passe") }
        return error(HttpStatus.BAD_REQUEST, custom ?: "informations incomplètes ou invalides")
    }

    @ExceptionHandler(HttpMessageNotReadableException::class, MethodArgumentTypeMismatchException::class)
    fun unreadable() = error(HttpStatus.BAD_REQUEST, "informations incomplètes ou invalides")

    @ExceptionHandler(PessimisticLockingFailureException::class)
    fun conflict(e: PessimisticLockingFailureException): ResponseEntity<ErrorResponse> {
        logger.warn("Conflit d'accès concurrent : {}", e.message)
        return error(HttpStatus.CONFLICT, "la randonnée est très demandée ; veuillez réessayer")
    }

    private fun error(
        status: HttpStatus,
        message: String,
    ) = ResponseEntity.status(status).body(ErrorResponse(message))
}
