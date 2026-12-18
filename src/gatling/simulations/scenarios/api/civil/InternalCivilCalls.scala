package scenarios.api.civil

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scenarios.utils.Environment
import utilities.AzureKeyVault

object InternalCivilCalls {

	val clientSecret = AzureKeyVault.loadClientSecret("ccd-perftest", "ccd-api-gateway-oauth2-client-secret", "CCD_CLIENT_SECRET")
	val scope = "openid profile roles"

	val UpdateDate =

		exec(http("API_Civil_UpdateDate")
			.put(Environment.civilUrl + "/testing-support/case/#{caseId}")
			.header("Authorization", "Bearer #{bearerToken}")
			.header("Content-type", "application/json")
			.body(ElFileBody("bodies/civil/UpdateClaimDate.json")))

			.pause(Environment.constantthinkTime)

	val RESPONDENTSOLICITORONE =

		exec(http("CCD_AuthLease")
			.post(Environment.s2sUrl + "/testing-support/lease")
			.header("Content-Type", "application/json")
			.body(StringBody("""{"microservice":"civil_service"}"""))
			.check(bodyString.saveAs("bearerToken")))

		.exec(http("CCD_GetBearerToken")
			.post(Environment.idamAPI + "/o/token")
			.formParam("client_id", "ccd_gateway")
			.formParam("client_secret", clientSecret)
			.formParam("grant_type", "password")
			.formParam("scope", scope)
			.formParam("username", "#{email}")
			.formParam("password", "#{password}")
			.header("Content-Type", "application/x-www-form-urlencoded")
			.check(status.is(200))
			.check(jsonPath("$.access_token").saveAs("access_token")))

		.exec(http("API_Civil_AssignDefendantSolicitor")
			.post(Environment.civilUrl + "/testing-support/assign-case/#{caseId}/RESPONDENTSOLICITORONE")
			.header("Authorization", "Bearer #{access_token}")
			.header("ServiceAuthorization", "#{bearerToken}")
			.header("Content-type", "application/json"))

}
