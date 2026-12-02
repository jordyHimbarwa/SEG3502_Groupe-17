package ca.cairn.hms.infrastructure.ccn

import ca.cairn.hms.domain.shared.GeoPoint
import ca.cairn.hms.domain.trail.OpeningSeason
import ca.cairn.hms.domain.trail.Trail
import ca.cairn.hms.domain.trail.TrailDifficulty
import com.fasterxml.jackson.databind.JsonNode
import org.springframework.stereotype.Component
import java.text.Normalizer
import java.time.MonthDay

/**
 * Couche anticorruption : traduit la couche « Paths and Trails » publiée par la CCN (GeoJSON d'ArcGIS)
 * dans le modèle du domaine. La CCN publie des segments ; un sentier du domaine regroupe les segments
 * qui portent le même nom (ou, à défaut, le même numéro).
 */
@Component
class NccTrailTranslator {
    fun translate(featureCollection: JsonNode): List<Trail> =
        featureCollection.path("features")
            .mapNotNull(::toSegment)
            .groupBy { it.name }
            .map { (name, segments) -> toTrail(name, segments) }
            .sortedBy { it.name }

    private data class Segment(
        val objectId: Long,
        val name: String,
        val hiking: String,
        val difficulty: TrailDifficulty?,
        val season: String,
        val sector: String,
        val lines: List<List<GeoPoint>>,
    )

    private fun toSegment(feature: JsonNode): Segment? {
        val p = feature.path("properties")
        val name = trailName(p.text("TRAIL_NAME_FR"), p.text("TRAIL_NUMB")) ?: return null
        val lines = lines(feature.path("geometry"))
        if (lines.isEmpty()) return null
        return Segment(
            objectId = p.path("OBJECTID").asLong(),
            name = name,
            hiking = p.text("HIKING"),
            difficulty = difficulty(p.text("DIFFICULTY")),
            season = p.text("SEASON"),
            sector = p.text("SECTOR"),
            lines = lines,
        )
    }

    private fun toTrail(
        name: String,
        segments: List<Segment>,
    ): Trail {
        val ordered = segments.sortedBy { it.objectId }
        val route = ordered.flatMap { it.lines }
        val start = route.first().first()
        val sector = ordered.map { sectorName(it.sector) }.firstOrNull { it != null }
        return Trail(
            id = "CCN-" + slug(name),
            name = name,
            // La difficulté d'un sentier est celle de son segment le plus difficile ; inconnue → modérée.
            difficulty = segments.mapNotNull { it.difficulty }.maxOrNull() ?: TrailDifficulty.MODERATE,
            openingSeason = season(segments.map { it.season }),
            hikingAllowed = segments.any { it.hiking == "Y" } && segments.none { it.hiking == "N" },
            startPoint = "Accès au sentier ${sector?.let { "— $it, " } ?: "— "}parc de la Gatineau",
            startLocation = start,
            route = route,
        )
    }

    private fun trailName(
        frenchName: String,
        number: String,
    ): String? {
        val name = frenchName.trim()
        val numb = number.trim()
        return when {
            name.isNotEmpty() && name != "N/A" && name != numb -> name
            numb.isNotEmpty() && numb != "N/A" -> "Sentier no $numb"
            else -> null
        }
    }

    private fun difficulty(value: String): TrailDifficulty? =
        when {
            value.startsWith("Easy") -> TrailDifficulty.EASY
            value.startsWith("Moderate") -> TrailDifficulty.MODERATE
            value.startsWith("Difficult") -> TrailDifficulty.DIFFICULT
            value.startsWith("Most Difficult") -> TrailDifficulty.VERY_DIFFICULT
            else -> null
        }

    /**
     * Saison la plus restrictive parmi les segments : « Été » de la CCN = saison estivale du parc
     * (1er mai au 30 novembre), « Hiver » = 1er décembre au 31 mars, sinon toute l'année.
     */
    private fun season(values: List<String>): OpeningSeason {
        val summer = values.any { it.startsWith("Summer") }
        val winter = values.any { it.startsWith("Winter") }
        return when {
            summer && !winter -> NCC_SUMMER
            winter && !summer -> OpeningSeason.WINTER
            else -> OpeningSeason.ALL_YEAR
        }
    }

    private fun sectorName(sector: String): String? =
        when (sector.trim().uppercase()) {
            "PARKWAY LOOP" -> "boucle des promenades"
            "PARKWAY" -> "promenades"
            "HEART OF PARK" -> "cœur du parc"
            "GATEWAY TO PARK" -> "porte d'entrée du parc"
            "CRESCENT", "CROISSANT" -> "secteur du Croissant"
            "SOUTH" -> "secteur sud"
            "WAKEFIELD" -> "secteur Wakefield"
            "CHELSEA" -> "secteur Chelsea"
            else -> null
        }

    /** Coordonnées GeoJSON [longitude, latitude] → points du domaine. */
    private fun lines(geometry: JsonNode): List<List<GeoPoint>> {
        fun line(coordinates: JsonNode) = coordinates.map { GeoPoint(it[1].asDouble(), it[0].asDouble()) }
        val coordinates = geometry.path("coordinates")
        return when (geometry.path("type").asText()) {
            "LineString" -> listOf(line(coordinates))
            "MultiLineString" -> coordinates.map(::line)
            else -> emptyList()
        }.filter { it.size >= 2 }
    }

    private fun JsonNode.text(field: String): String = path(field).takeUnless { it.isNull || it.isMissingNode }?.asText().orEmpty()

    private fun slug(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')

    companion object {
        val NCC_SUMMER = OpeningSeason(MonthDay.of(5, 1), MonthDay.of(11, 30))
    }
}
