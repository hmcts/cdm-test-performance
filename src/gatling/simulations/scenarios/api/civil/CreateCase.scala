package scenarios.api.civil

import ccd._
import io.gatling.core.Predef._

object CreateCase {

	val feedCivilUserData = csv("CivilUserData.csv").circular

	val execute =

		feed(feedCivilUserData)
		.exec(CcdHelper.createCase("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "CREATE_CLAIM", "bodies/civil/CivilCreateUnspecifiedClaim.json"))

}
