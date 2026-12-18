package scenarios.api.civil

import ccd._
import io.gatling.core.Predef._
import scenarios.api.payments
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
//		.exec(InternalCivilCalls.UpdateDate)
		.feed(feedCivilDefendantSolicitorData)
		.exec(S2S.s2s("civil_service"))
		.exec(IdamLogin.GetIdamToken)
		.exec(InternalCivilCalls.RESPONDENTSOLICITORONE)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "ACKNOWLEDGE_CLAIM", "bodies/civil/CCD_Civil_AcknowledgeClaim.json"))
		.pause(60)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "DEFENDANT_RESPONSE", "bodies/civil/CCD_Civil_DefendantResponse.json"))


}
