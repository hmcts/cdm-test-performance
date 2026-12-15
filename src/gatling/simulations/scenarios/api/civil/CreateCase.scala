package scenarios.api.civil

import ccd._
import io.gatling.core.Predef._
import utilities.{DateUtils, StringUtils}

object CreateCase {

	val feedCivilUserData = csv("CivilUserData.csv").circular

	val execute =

		exec(_.setAll("randomString" -> StringUtils.randomString(5),
			"dob" -> DateUtils.getDatePastRandom("yyyy-MM-dd", minYears = 20, maxYears = 50),
			"todayDate" -> DateUtils.getDateNow("yyyy-MM-dd")))

		.feed(feedCivilUserData)
		.exec(CcdHelper.createCase("#{email}", "#{password}", CcdCaseTypes.CIVIL_CIVIL, "CREATE_CLAIM", "bodies/civil/CivilCreateUnspecifiedClaim.json"))

}
