package ca.cairn.hms.application.usecases

import ca.cairn.hms.application.dtos.queries.ListTrailsQuery
import ca.cairn.hms.application.dtos.queries.TrailUsageReportQuery
import ca.cairn.hms.application.dtos.results.TrailDto
import ca.cairn.hms.application.dtos.results.TrailUsageReportDto

/** Cas d'utilisation : Générer un rapport d'utilisation des sentiers. Réservé aux administrateurs. */
interface GenerateTrailUsageReport {
    /** Liste des sentiers proposés pour le rapport. */
    fun listTrails(query: ListTrailsQuery): List<TrailDto>

    fun generateTrailUsageReport(query: TrailUsageReportQuery): TrailUsageReportDto
}
