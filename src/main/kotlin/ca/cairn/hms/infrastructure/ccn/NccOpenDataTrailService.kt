package ca.cairn.hms.infrastructure.ccn

import ca.cairn.hms.application.services.CcnServiceUnavailableException
import ca.cairn.hms.application.services.CcnTrailService
import ca.cairn.hms.domain.trail.Trail
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ResourceLoader
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.net.URI
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Adaptateur des données ouvertes de la CCN : interroge le service ArcGIS « Paths and Trails »
 * (couche publiée par la CCN) et met la réponse en cache. Si la CCN ne répond pas,
 * [CcnServiceUnavailableException] est levée et le cas d'utilisation se rabat sur la copie locale.
 *
 * La réplication initiale de la copie locale provient d'un instantané du même jeu de données,
 * inclus dans l'application ([snapshot]).
 */
@Component
class NccOpenDataTrailService(
    @Value("\${cairn.ccn.url}") private val url: String,
    @Value("\${cairn.ccn.timeout:PT5S}") timeout: Duration,
    @Value("\${cairn.ccn.cache-ttl:PT1H}") private val cacheTtl: Duration,
    private val translator: NccTrailTranslator,
    private val objectMapper: ObjectMapper,
    private val resourceLoader: ResourceLoader,
    private val clock: Clock,
) : CcnTrailService {
    private val logger = LoggerFactory.getLogger(javaClass)

    private val client =
        RestClient.builder()
            .requestFactory(
                SimpleClientHttpRequestFactory().apply {
                    setConnectTimeout(timeout)
                    setReadTimeout(timeout)
                },
            ).build()

    private data class Cache(val fetchedAt: Instant, val trails: Map<String, Trail>)

    @Volatile
    private var cache: Cache? = null

    override fun findTrail(trailId: String): Trail? = trails()[trailId]

    override fun listTrails(): List<Trail> = trails().values.toList()

    /** Instantané répliqué des données de la CCN (src/main/resources/ncc). */
    fun snapshot(): List<Trail> =
        resourceLoader.getResource(SNAPSHOT).inputStream.use { translator.translate(objectMapper.readTree(it)) }

    private fun trails(): Map<String, Trail> {
        val now = clock.instant()
        cache?.takeIf { it.fetchedAt.plus(cacheTtl).isAfter(now) }?.let { return it.trails }
        val fetched = fetch().associateBy { it.id }
        cache = Cache(now, fetched)
        return fetched
    }

    private fun fetch(): List<Trail> =
        try {
            val body = client.get().uri(URI.create(url)).retrieve().body(JsonNode::class.java)
            if (body == null || !body.has("features")) throw IllegalStateException("réponse inattendue")
            translator.translate(body).also { if (it.isEmpty()) throw IllegalStateException("aucun sentier") }
        } catch (e: Exception) {
            logger.warn("Données de la CCN indisponibles : {}", e.message)
            throw CcnServiceUnavailableException()
        }

    companion object {
        const val SNAPSHOT = "classpath:ncc/gatineau-park-trails.geojson"
    }
}
