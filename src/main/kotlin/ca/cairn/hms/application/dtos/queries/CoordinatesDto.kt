package ca.cairn.hms.application.dtos.queries

import ca.cairn.hms.domain.shared.GeoPoint

/** Coordonnées géographiques (WGS 84) échangées avec l'interface utilisateur. */
data class CoordinatesDto(
    val latitude: Double,
    val longitude: Double,
) {
    fun toGeoPoint() = GeoPoint(latitude, longitude)

    companion object {
        fun of(point: GeoPoint) = CoordinatesDto(point.latitude, point.longitude)
    }
}
