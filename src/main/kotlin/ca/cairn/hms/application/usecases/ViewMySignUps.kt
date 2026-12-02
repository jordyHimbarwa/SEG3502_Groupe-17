package ca.cairn.hms.application.usecases

import ca.cairn.hms.application.dtos.queries.ListMySignUpsQuery
import ca.cairn.hms.application.dtos.results.MySignUpDto

/** Consultation des inscriptions du randonneur connecté (étape préalable à Annuler une inscription). */
interface ViewMySignUps {
    fun listMySignUps(query: ListMySignUpsQuery): List<MySignUpDto>
}
