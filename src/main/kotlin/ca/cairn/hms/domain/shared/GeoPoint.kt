package ca.cairn.hms.domain.shared

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Objet-valeur : position géographique (WGS 84), par exemple un point de rencontre ou un point du tracé d'un sentier. */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
) {
    init {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) violation("coordonnées invalides")
    }

    /** Distance orthodromique (formule de haversine), en mètres. */
    fun distanceTo(other: GeoPoint): Double {
        val dLat = Math.toRadians(other.latitude - latitude)
        val dLon = Math.toRadians(other.longitude - longitude)
        val a =
            sin(dLat / 2).pow(2) +
                cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
    }

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0
    }
}
