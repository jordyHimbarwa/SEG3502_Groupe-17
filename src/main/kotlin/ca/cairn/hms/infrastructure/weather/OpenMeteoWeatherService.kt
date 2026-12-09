package ca.cairn.hms.infrastructure.weather

import ca.cairn.hms.application.services.WeatherCondition
import ca.cairn.hms.application.services.WeatherForecast
import ca.cairn.hms.application.services.WeatherService
import ca.cairn.hms.application.services.WeatherServiceUnavailableException
import ca.cairn.hms.domain.shared.GeoPoint
import com.fasterxml.jackson.databind.JsonNode
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.time.Duration
import java.time.LocalDate

/**
 * Adaptateur du service météorologique Open-Meteo (gratuit, sans clé d'API).
 * Toute erreur (adresse invalide, délai dépassé, réponse inattendue) est traduite en
 * [WeatherServiceUnavailableException] ; le cas d'utilisation envoie alors le rappel sans avertissement.
 */
@Component
class OpenMeteoWeatherService(
    @Value("\${cairn.weather.url}") private val url: String,
    @Value("\${cairn.weather.timeout:PT3S}") timeout: Duration,
) : WeatherService {
    private val logger = LoggerFactory.getLogger(javaClass)

    private val client =
        RestClient.builder()
            .requestFactory(
                SimpleClientHttpRequestFactory().apply {
                    setConnectTimeout(timeout)
                    setReadTimeout(timeout)
                },
            ).build()

    override fun forecast(
        location: GeoPoint,
        date: LocalDate,
    ): WeatherForecast {
        val response =
            try {
                client.get()
                    .uri(
                        "$url?latitude={lat}&longitude={lon}&daily=weather_code&timezone={tz}&start_date={d}&end_date={d}",
                        mapOf(
                            "lat" to location.latitude,
                            "lon" to location.longitude,
                            "tz" to "America/Toronto",
                            "d" to date,
                        ),
                    ).retrieve()
                    .body(JsonNode::class.java)
            } catch (e: Exception) {
                logger.warn("Service météorologique indisponible : {}", e.message)
                throw WeatherServiceUnavailableException()
            }
        val code = response?.path("daily")?.path("weather_code")?.path(0)
        if (code == null || !code.isNumber) throw WeatherServiceUnavailableException()
        return WeatherForecast(conditionOf(code.asInt()))
    }

    /** Codes météo de l'OMM (WMO) utilisés par Open-Meteo. */
    private fun conditionOf(code: Int): WeatherCondition =
        when (code) {
            0, 1 -> WeatherCondition.SUNNY
            in 71..77, 85, 86 -> WeatherCondition.SNOW
            in 51..67, in 80..82, in 95..99 -> WeatherCondition.RAIN
            else -> WeatherCondition.CLOUDY
        }
}
