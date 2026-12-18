package scenarios.api.civil

import ccd._
import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scenarios.api._
import scenarios.utils._

object CreateCaseToDecisionOutcome {

	val feedCivilClaimantSolicitorData = csv("CivilClaimantSolicitorUserData.csv").circular
	val feedCivilDefendantSolicitorData = csv("CivilDefendantSolicitorUserData.csv").circular
	val feedCivilUserData = csv("CivilUserData.csv").circular

	val execute =

		feed(feedCivilClaimantSolicitorData)
		.exec(CcdHelper.createCase("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "CREATE_CLAIM", "bodies/civil/CCD_Civil_CreateClaim.json"))
		.pause(60)
		.exec(payments.AddCivilPayment)
		.pause(60)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "NOTIFY_DEFENDANT_OF_CLAIM", "bodies/civil/CCD_Civil_NotifyDefendantOfClaim.json"))
		.pause(60)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "NOTIFY_DEFENDANT_OF_CLAIM_DETAILS", "bodies/civil/CCD_Civil_NotifyDefendantOfClaimDetails.json"))
		.pause(60)
//		exec(_.set("caseId", "1797604487517165"))
		.exec(session => session.removeAll( "bearerToken", "authToken", "email", "password"))
		.feed(feedCivilDefendantSolicitorData)
		.exec(InternalCivilCalls.RESPONDENTSOLICITORONE)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "ACKNOWLEDGE_CLAIM", "bodies/civil/CCD_Civil_AcknowledgeClaim.json"))
		.pause(60)
		.feed(feedCivilUserData)
		.exec(CcdHelper.uploadDocumentToCdam("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL.copy(microservice = "civil_service"), "1MB.pdf", additionalChecks = Seq(
			jsonPath("$.documents[0]._links.self.href").saveAs("claimResponseDocumentURL"),
			jsonPath("$.documents[0].hashToken").saveAs("claimResponseDocumentHash")
			)))
		.exec(CcdHelper.uploadDocumentToCdam("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL.copy(microservice = "civil_service"), "1MB.pdf", additionalChecks = Seq(
			jsonPath("$.documents[0]._links.self.href").saveAs("DraftDecisionDocumentURL"),
			jsonPath("$.documents[0].hashToken").saveAs("DraftDecisionDocumentHash")
		)))
		.feed(feedCivilDefendantSolicitorData)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "DEFENDANT_RESPONSE", "bodies/civil/CCD_Civil_DefendantResponse.json"))
}