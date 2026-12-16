package scenarios.api.civil

import ccd._
import io.gatling.core.Predef._

object CreateCaseToDecisionOutcome {

	val feedCivilClaimantSolicitorData = csv("CivilClaimantSolicitorUserData.csv").circular
	val feedCivilUserData = csv("CivilUserData.csv").circular

	val execute =

		feed(feedCivilUserData)
		.exec(CcdHelper.createCase("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "CREATE_CLAIM", "bodies/civil/CCD_Civil_CreateClaim.json"))
		.pause(60)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "NOTIFY_DEFENDANT_OF_CLAIM", "bodies/civil/CCD_Civil_NotifyDefendantOfClaim.json"))
		.pause(60)
		.exec(CcdHelper.addCaseEvent("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "#{caseId}", "NOTIFY_DEFENDANT_OF_CLAIM_DETAILS", "bodies/civil/CCD_Civil_NotifyDefendantOfClaimDetails.json"))



}
