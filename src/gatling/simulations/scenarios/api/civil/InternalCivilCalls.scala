package scenarios.api.civil

import io.gatling.core.Predef._
import io.gatling.http.Predef.http
import scenarios.utils.Environment

object InternalCivilCalls {

	val UpdateDate =

		exec(http("API_Civil_UpdateDate")
			.put(Environment.civilUrl + "/testing-support/case/#{caseId}")
			.header("Authorization", "Bearer #{bearerToken}")
			.header("Content-type", "application/json")
			.body(ElFileBody("bodies/civil/UpdateClaimDate.json")))

			.pause(Environment.constantthinkTime)

	val RESPONDENTSOLICITORONE =

		exec(http("API_Civil_AssignDefendantSolicitor")
			.post(Environment.civilUrl + "/testing-support/assign-case/#{caseId}/RESPONDENTSOLICITORONE")
			.header("Authorization", "Bearer #{bearerToken}")
			.header("Content-type", "application/json"))

}
