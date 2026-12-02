package ca.cairn.hms.infrastructure.security

import ca.cairn.hms.application.services.AuthenticationService
import ca.cairn.hms.domain.shared.UnauthenticatedException
import ca.cairn.hms.infrastructure.persistence.UserAccountEntity
import ca.cairn.hms.infrastructure.persistence.UserAccountJpaRepository
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import java.util.UUID

/** Utilisateur authentifié conservé dans la session. */
class CairnUserPrincipal(
    val id: UUID,
    private val email: String,
    private val passwordHash: String,
    val administrator: Boolean,
) : UserDetails {
    override fun getAuthorities(): Collection<GrantedAuthority> =
        buildList {
            add(SimpleGrantedAuthority("ROLE_USER"))
            if (administrator) add(SimpleGrantedAuthority("ROLE_ADMIN"))
        }

    override fun getPassword(): String = passwordHash

    override fun getUsername(): String = email

    companion object {
        private const val serialVersionUID = 1L
    }
}

@Service
class CairnUserDetailsService(
    private val accounts: UserAccountJpaRepository,
) : UserDetailsService {
    override fun loadUserByUsername(username: String): UserDetails {
        val account = accounts.findByEmailIgnoreCase(username.trim()) ?: throw UsernameNotFoundException("compte introuvable")
        return CairnUserPrincipal(account.id, account.email, account.passwordHash, account.administrator)
    }
}

/**
 * Adaptateur du service d'authentification (sous-domaine générique Identité) sur Spring Security.
 * « Authentifié » signifie : l'utilisateur est celui de la session HTTP courante. Ainsi, un contrôleur ne
 * peut pas agir au nom d'un autre utilisateur, même s'il transmet un autre identifiant.
 */
@Component
class SpringAuthenticationService(
    private val accounts: UserAccountJpaRepository,
    private val passwordEncoder: PasswordEncoder,
    private val authenticationManager: AuthenticationManager,
    private val securityContextRepository: SecurityContextRepository,
) : AuthenticationService {
    override fun isAuthenticated(userId: UUID): Boolean = currentPrincipal()?.id == userId

    override fun isAdministrator(userId: UUID): Boolean = accounts.findById(userId).map { it.administrator }.orElse(false)

    override fun createCredentials(
        userId: UUID,
        email: String,
        password: String,
    ) {
        accounts.save(UserAccountEntity(userId, email.trim().lowercase(), passwordEncoder.encode(password), administrator = false))
    }

    override fun logIn(
        email: String,
        password: String,
    ): UUID {
        val authentication =
            try {
                authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password))
            } catch (_: AuthenticationException) {
                throw UnauthenticatedException(INVALID_CREDENTIALS)
            }
        val (request, response) = currentExchange()
        // Protection contre la fixation de session : nouvel identifiant de session à la connexion.
        if (request.getSession(false) != null) request.changeSessionId()
        val context = SecurityContextHolder.createEmptyContext().apply { this.authentication = authentication }
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, request, response)
        return (authentication.principal as CairnUserPrincipal).id
    }

    override fun logOut() {
        val (request, _) = currentExchange()
        SecurityContextHolder.clearContext()
        request.getSession(false)?.invalidate()
    }

    override fun emailOf(userId: UUID): String? = accounts.findById(userId).map { it.email }.orElse(null)

    private fun currentPrincipal(): CairnUserPrincipal? = SecurityContextHolder.getContext().authentication?.principal as? CairnUserPrincipal

    private fun currentExchange() =
        (RequestContextHolder.currentRequestAttributes() as ServletRequestAttributes).let { it.request to it.response!! }

    companion object {
        const val INVALID_CREDENTIALS = "identifiants invalides"
    }
}
