package ca.cairn.hms.domain.trail

import ca.cairn.hms.domain.shared.GeoPoint
import java.time.LocalDate

/**
 * Entité racine de l'agrégat Sentier. Les données proviennent de la CCN ;
 * le système en conserve une copie locale.
 */
class Trail(
    val id: String,
    val name: String,
    val difficulty: TrailDifficulty,
    val openingSeason: OpeningSeason,
    val hikingAllowed: Boolean,
    val startPoint: String,
    /** Position du point de départ ; sert aux prévisions météorologiques. */
    val startLocation: GeoPoint? = null,
    /** Tracé du sentier publié par la CCN : une suite de segments, chacun une suite de points. */
    val route: List<List<GeoPoint>> = emptyList(),
) {
    fun isOpenOn(date: LocalDate): Boolean = openingSeason.contains(date)

    /** Distance en mètres entre un point et le sentier (point du tracé le plus proche) ; null si la position du sentier est inconnue. */
    fun distanceTo(point: GeoPoint): Double? =
        route.asSequence().flatten().minOfOrNull { it.distanceTo(point) } ?: startLocation?.distanceTo(point)
}
