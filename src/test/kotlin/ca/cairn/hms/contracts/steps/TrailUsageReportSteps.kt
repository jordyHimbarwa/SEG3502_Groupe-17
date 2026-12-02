package ca.cairn.hms.contracts.steps

import ca.cairn.hms.application.dtos.queries.TrailUsageReportQuery
import ca.cairn.hms.application.dtos.results.TrailUsageReportDto
import ca.cairn.hms.application.usecases.GenerateTrailUsageReport
import ca.cairn.hms.contracts.support.French
import ca.cairn.hms.contracts.support.ScenarioContext
import ca.cairn.hms.contracts.support.TestData
import ca.cairn.hms.stubs.DomainEventEmitterStub
import ca.cairn.hms.stubs.HikeRepositoryStub
import ca.cairn.hms.stubs.SignUpRepositoryStub
import ca.cairn.hms.stubs.TrailRepositoryStub
import io.cucumber.datatable.DataTable
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import java.time.LocalDate
import java.util.UUID

class TrailUsageReportSteps(
    private val world: ScenarioContext,
    private val data: TestData,
    private val trails: TrailRepositoryStub,
    private val hikes: HikeRepositoryStub,
    private val signUps: SignUpRepositoryStub,
    private val events: DomainEventEmitterStub,
    private val generateTrailUsageReport: GenerateTrailUsageReport,
) {
    @Given("""^les randonnées suivantes sur le sentier "([^"]*)" :$""")
    fun hikesOnTrail(
        trailName: String,
        table: DataTable,
    ) {
        val trailId = "T-${trailName.hashCode().toUInt()}"
        table.asMaps().forEach {
            val status = French.hikeStatus(it["statut"]!!)
            val hike =
                data.hike(
                    title = it["titre"]!!,
                    status = status,
                    schedule = data.defaultSchedule(status, LocalDate.parse(it["date"]!!)),
                    trailName = trailName,
                    trailId = trailId,
                )
            data.confirmedParticipants(hike.id, it["confirmées"]!!.toInt())
        }
    }

    @When("""^l'administrateur génère le rapport du sentier "([^"]*)" du "([^"]*)" au "([^"]*)"$""")
    fun administratorGeneratesReport(
        trailName: String,
        start: String,
        end: String,
    ) = generate(world.administratorId!!, trailName, start, end)

    @When("""^"([^"]*)" génère le rapport du sentier "([^"]*)" du "([^"]*)" au "([^"]*)"$""")
    fun userGeneratesReport(
        email: String,
        trailName: String,
        start: String,
        end: String,
    ) = generate(world.userId(email), trailName, start, end)

    private fun generate(
        requesterId: UUID,
        trailName: String,
        start: String,
        end: String,
    ) {
        val trailId = trails.findAll().first { it.name == trailName }.id
        world.countBefore = signUps.findAll().size + hikes.count()
        world.snapshot = events.events.size
        world.attempt {
            world.snapshot =
                generateTrailUsageReport.generateTrailUsageReport(
                    TrailUsageReportQuery(requesterId, trailId, LocalDate.parse(start), LocalDate.parse(end)),
                )
        }
    }

    @Then("""^le rapport compte (\d+) randonnées?, (\d+) participants? et (\d+) randonnées? annulées?$""")
    fun reportCounts(
        hikeCount: Int,
        participants: Int,
        cancelled: Int,
    ) {
        assertNull(world.error, "Rapport refusé : ${world.error?.message}")
        val report = world.snapshot as TrailUsageReportDto
        assertEquals(hikeCount, report.hikeCount, "Nombre de randonnées")
        assertEquals(participants, report.participantCount, "Nombre de participants")
        assertEquals(cancelled, report.cancelledHikeCount, "Nombre de randonnées annulées")
    }

    @Then("""^aucune donnée n'est modifiée$""")
    fun nothingModified() {
        assertEquals(world.countBefore, signUps.findAll().size + hikes.count())
        assertTrue(events.events.isEmpty(), "Aucun événement de domaine n'est émis par un rapport")
    }
}
