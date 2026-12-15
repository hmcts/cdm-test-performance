package simulations

//import com.typesafe.config.{Config, ConfigFactory}
import io.gatling.commons.stats.assertion.Assertion
import io.gatling.core.Predef._
import io.gatling.core.controller.inject.open.OpenInjectionStep
import io.gatling.core.structure.{ChainBuilder, ScenarioBuilder}
import io.gatling.core.pause.PauseType
import io.gatling.core.scenario.Simulation
import scenarios.api._
import scenarios.utils._
import ccd._

import scala.concurrent.duration._

class CCD_PerformanceRegression extends Simulation  {

  /* TEST TYPE DEFINITION */
	/* pipeline = nightly pipeline against the AAT environment (see the Jenkins_nightly file) */
	/* perftest (default) = performance test against the perftest environment */
	val testType = scala.util.Properties.envOrElse("TEST_TYPE", "perftest")

	//set the environment based on the test type
	val environment = testType match{
		case "perftest" => "perftest"
		case "pipeline" => "perftest"
		case _ => "**INVALID**"
	}

	/* ******************************** */
	/* ADDITIONAL COMMAND LINE ARGUMENT OPTIONS */
	val debugMode = System.getProperty("debug", "off") //runs a single user e.g. ./gradlew gatlingRun -Ddebug=on (default: off)
	val env = System.getProperty("env", environment) //manually override the environment aat|perftest e.g. ./gradlew gatlingRun -Denv=aat
	/* ******************************** */

	/* PERFORMANCE TEST CONFIGURATION */
	val probateTargetPerHour:Double = 800
	val cmcTargetPerHour:Double = 800
  val iacTargetPerHour:Double = 800
  val fplTargetPerHour:Double = 800
  val nfdTargetPerHour:Double = 800
  val stTargetPerHour:Double = 800
  val etCaseworkerTargetPerHour:Double = 60
  val etCitizenTargetPerHour:Double = 60
  val civilTargetPerHour:Double = 60
  val caseFileViewTargetPerHour:Double = 100
  val caseActivityUsers:Double = 2000
  val searchUsers:Double = 800
  val esUsers:Double = 1200
  val definitionStoreUsers:Double = 300

	val rampUpDurationMins = 5
	val rampDownDurationMins = 5
	val testDurationMins = 60

	val numberOfPipelineUsers = 5
	val pipelinePausesMillis:Long = 3000 //3 seconds

	//Determine the pause pattern to use:
	//Performance test = use the pauses defined in the scripts
	//Pipeline = override pauses in the script with a fixed value (pipelinePauseMillis)
	//Debug mode = disable all pauses
	val pauseOption:PauseType = debugMode match{
		case "off" if testType == "perftest" => constantPauses
		case "off" if testType == "pipeline" => customPauses(pipelinePausesMillis)
		case _ => disabledPauses
	}

  //Perftest Data
  val feedSSCSUserData = csv("SSCSUserData.csv").circular
  val feedProbateUserDataPerftest = csv("ProbateUserData.csv").circular
  val feedCMCUserData = csv("CMCUserData.csv").circular
  val feedDivorceUserData = csv("DivorceSolUserData.csv").circular
  val feedIACUserData = csv("IACUserData.csv").circular
  val feedFPLUserData = csv("FPLUserData.csv").circular
  val feedEthosUserData = csv("EthosUserData.csv").circular
  val feedNFDUserData = csv("NFDUserData.csv").circular
  val feedSTUserData = csv("STUserData.csv").circular
  val feedETUserData = csv("ETUserData.csv").circular
  val feedSolicitorETUserData = csv("ETSolicitorUserData.csv").circular
  val feedETCitizenData = csv("ETCitizenData.csv").circular
  val feedETCaseData = csv("ETCaseData.csv").random
  val feedETRespondentData = csv("ETRespondentData.csv").circular
  val feedJurisdictions = csv("Jurisdictions.csv").random
  val feedCivilClaimantSolicitorData = csv("CivilClaimantSolicitorUserData.csv").circular
  val feedCivilDefendantSolicitorData = csv("CivilDefendantSolicitorUserData.csv").circular
  val feedCivilCaseworkerData = csv("CivilCaseworkerUserData.csv").circular

  //AAT Data
  val feedProbateUserDataAAT = csv("AATProbateUserData.csv").circular

  //Gatling specific configs, required for perf testing
  val BaseURL = Environment.baseURL
//  val config: Config = ConfigFactory.load()

  val httpProtocol = Environment.HttpProtocol
    .baseUrl(Environment.baseURL.replace("#{env}", s"${env}"))
    .doNotTrackHeader("1")
    .disableCaching

  /*================================================================================================

  The below scenarios are required for CCD Regression Performance Testing

  ================================================================================================*/

  def buildScenario(caseType: CcdCaseType, createCase: ChainBuilder): ScenarioBuilder = {
    scenario(s"${caseType.name} - Create Case & Case Events")
      .exitBlockOnFail {
        exec(_.set("env", env).set("caseType", caseType.caseTypeId))
        .exec(createCase)
      }
  }

  val IACScenario = buildScenario(CcdCaseTypes.IA_Asylum, iac.CreateCase.execute)
  val ProbateScenario = buildScenario(CcdCaseTypes.PROBATE_GrantOfRepresentation, probate.CreateCase.execute)


   //CCD API - Create & Case Event Journeys
  val API_ProbateCreateCase = scenario("Probate Case Create")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .doSwitch(s"${env}") (
        "perftest" -> feed(feedProbateUserDataPerftest),
        "aat" -> feed(feedProbateUserDataAAT)
       )
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_ProbateCreate)
      .exec(S2S.s2s("probate_backend")) 
      .exec(ccddatastore.CCDAPI_ProbateCaseEvents)
    }


  val API_SSCSCreateCase = scenario("SSCS Case Create")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedSSCSUserData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_SSCSCreate)
      .exec(S2S.s2s("sscs"))
      .exec(ccddatastore.CCDAPI_SSCSCaseEvents)
    }

  val API_CMCCreateCase = scenario("CMC Case Create")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedCMCUserData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CMCCreate)
      .exec(ccddatastore.CCDAPI_CMCCaseEvents)
    }

    val API_IACCreateCase = scenario("IAC Case Create")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedIACUserData)
      .exec(IdamLogin.GetIdamToken)   
      .exec(S2S.s2s("xui_webapp"))   
      .exec(ccddatastore.CCDAPI_IACCreate)
    }

  val API_FPLCreateCase = scenario("FPL Case Create")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedFPLUserData)
      .exec(IdamLogin.GetIdamToken) 
      .exec(ccddatastore.CCDAPI_FPLCreate)
      .exec(S2S.s2s("xui_webapp"))
      .exec(ccddatastore.CCDAPI_FPLCaseEvents)
    }

  val API_NFDCreateCase = scenario("NFD Case Create")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedNFDUserData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_DivorceNFDCreate)
    }

  val API_STCreateCase = scenario("Special Tribs Case Create")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
        .exec(S2S.s2s("ccd_data"))
        .feed(feedSTUserData)
        .exec(IdamLogin.GetIdamToken)
        .exec(ccddatastore.CCDAPI_SpecialTribunalsCreate)
        .exec(ccddatastore.CCDAPI_SpecialTribunalsBuildCaseEvent)
        .exec(ccddatastore.CCDAPI_SpecialTribunalsViewCase)
        .exec(ccddatastore.CCDAPI_SpecialTribunalsGetEvents)
    }

  val API_ET1CaseworkerCreateAndProgress = scenario("ET1 Caseworker Create and Progress Case")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedETUserData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_ET1CaseworkerCreate)
      .exec(ccddatastore.CCDAPI_ET1CaseworkerVetting)
      .exec(ccddatastore.CCDAPI_ET1CaseworkerAcceptCase)
      .exec(ccddatastore.CCDAPI_ET1CaseworkerGenerateCorrespondence)
    }

  val API_ET1SolicitorCreateProgressAndET3Response = scenario("ET1 Solicitor Create and Progress Case then ET3 Response")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      //ET Solicitor Create
      .exec(S2S.s2s("ccd_data"))
      .feed(feedSolicitorETUserData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_ET1SolicitorCreate)
      .exec(ccddatastore.CCDAPI_ET1SolicitorSectionOne)
      .exec(ccddatastore.CCDAPI_ET1SolicitorSectionTwo)
      .exec(ccddatastore.CCDAPI_ET1SolicitorSectionThree)
      .exec(ccddatastore.CCDAPI_ET1SolicitorSubmit)
      // ET Caseworker Progression
      .feed(feedETUserData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_ET1CaseworkerVetting)
      .exec(ccddatastore.CCDAPI_ET1CaseworkerAcceptCase)
      .exec(ccddatastore.CCDAPI_ET1CaseworkerGenerateCorrespondence)
      //ET3 Response 
      .exec(S2S.s2s("ccd_data"))
      .exec(S2S.s2s("aac_manage_case_assignment"))
      //.feed(feedETRespondentData)
      .exec(ccddatastore.IDAM_CreateCitizenDefendantUser)
      .exec(ccddatastore.CCDAPI_ETCitizenGetIdamToken)
      .exec(ccddatastore.CCDAPI_ET3SelfAssign)
      .exec(ccddatastore.CCDAPI_ET3RespondentUpdate)
      .exec(ccddatastore.ETCOS_ET3Submit)
      .exec(ccddatastore.IDAM_DeleteCitizenRespondentUser)
    }

  val API_ET1CitizenCreate = scenario("ET1 Citizen Create Case")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(_.set("Jurisdiction", "EMPLOYMENT"))
      .exec(_.set("CaseType", "ET_EnglandWales"))
      .exec(S2S.s2s("ccd_data"))
      //.feed(feedETCitizenData)
      .exec(ccddatastore.IDAM_CreateCitizenAppUser)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_ET1CitizenCreate)
      .exec(ccddatastore.CCDAPI_ET1CitizenUpdate)
      .exec(ccddatastore.CCDAPI_ET1CitizenSubmit)
      .exec(ccddatastore.IDAM_DeleteCitizenUser)
    }

  // Civil (Unspecified) Scenarios
  // The main happy path runs through claimant solicitor (create + notify), defendant solicitor
  // (acknowledge + respond), claimant solicitor (claimant response), then caseworker (SDO onwards).
  // Separate terminal-branch scenarios branch off from different points.

  val API_CivilCreateAndProgressToDecisionOutcome = scenario("Civil - Create Claim to Decision Outcome")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      // --- Claimant Solicitor: create claim and notify ---
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaimDetails)
      // --- Defendant Solicitor: acknowledge and respond ---
      .feed(feedCivilDefendantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilAcknowledgeClaim)
      .exec(ccddatastore.CCDAPI_CivilDefendantResponse)
      // --- Claimant Solicitor: claimant response (proceeds to Judicial Referral) ---
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilClaimantResponse)
      // --- Caseworker: SDO, hearing, decision outcome ---
      .feed(feedCivilCaseworkerData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateSDO)
      .exec(ccddatastore.CCDAPI_CivilHearingScheduled)
      .exec(ccddatastore.CCDAPI_CivilHearingFeePaid)
      .exec(ccddatastore.CCDAPI_CivilMoveToDecisionOutcome)
    }

  val API_CivilCreateAndStayCase = scenario("Civil - Create Claim and Stay Case")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaimDetails)
      .feed(feedCivilDefendantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilAcknowledgeClaim)
      .exec(ccddatastore.CCDAPI_CivilDefendantResponse)
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilClaimantResponse)
      .feed(feedCivilCaseworkerData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateSDO)
      .exec(ccddatastore.CCDAPI_CivilStayCase)
    }

  val API_CivilCreateAndSettleClaim = scenario("Civil - Create Claim and Settle")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaimDetails)
      .feed(feedCivilDefendantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilAcknowledgeClaim)
      .exec(ccddatastore.CCDAPI_CivilDefendantResponse)
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilClaimantResponse)
      .feed(feedCivilCaseworkerData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateSDO)
      .exec(ccddatastore.CCDAPI_CivilSettleClaim)
    }

  val API_CivilCreateAndDiscontinueClaim = scenario("Civil - Create Claim and Discontinue")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaim)
      .exec(ccddatastore.CCDAPI_CivilNotifyDefendantOfClaimDetails)
      .feed(feedCivilDefendantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilAcknowledgeClaim)
      .exec(ccddatastore.CCDAPI_CivilDefendantResponse)
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilClaimantResponse)
      .feed(feedCivilCaseworkerData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateSDO)
      .exec(ccddatastore.CCDAPI_CivilDiscontinueClaim)
    }

  val API_CivilCreateAndCaseProceedsOffline = scenario("Civil - Create Claim and Case Proceeds Offline")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedCivilClaimantSolicitorData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCreateClaim)
      .feed(feedCivilCaseworkerData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_CivilCaseProceedsOffline)
    }

  val API_ETViewCaseAndEvents = scenario("ET View Case and Get Events")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedETCaseData)
      .feed(feedETUserData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_ETViewCase)
      .exec(ccddatastore.CCDAPI_ETGetEvents)
    }

  val API_ET3CitizenRespondent = scenario("ET3 Citizen Respondent")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .exec(S2S.s2s("aac_manage_case_assignment"))
      //.feed(feedETCitizenData)
      .exec(ccddatastore.IDAM_CreateCitizenDefendantUser)
      .feed(feedETRespondentData)
      .exec(IdamLogin.GetIdamToken)
      .exec(ccddatastore.CCDAPI_ET3SelfAssign)
      .exec(ccddatastore.CCDAPI_ET3RespondentUpdate)
      .exec(ccddatastore.ETCOS_ET3Submit)
      .exec(ccddatastore.IDAM_DeleteCitizenRespondentUser)
    }

  //CCD Case Activity Requests
  val CaseActivityListScn = scenario("CCD Case Activity List Requests")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(ccdcaseactivity.CDSGetRequest)
      .repeat(250) {
        exec(ccdcaseactivity.CaseActivityList)
      }
    }
  
  val CaseActivityScn = scenario("CCD Case Activity Requests")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(ccdcaseactivity.CDSGetRequest)
      .repeat(400) {
        exec(ccdcaseactivity.CaseActivityRequest)
      }
    }

  //CCD Search Requests (non-Elastic Search)
  val CCDSearchView = scenario("CCD Search and View Cases")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_data"))
      .feed(feedEthosUserData)
      .exec(IdamLogin.GetIdamToken) 
      .repeat(100) {
        exec(ccddatastore.CCDAPI_EthosJourney)
      }
    }

  //CCD Elastic Search Requests
  val CCDElasticSearch = scenario("CCD - Elastic Search")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(elasticsearch.CDSGetRequest)
      .exec(GetUserProfile.SearchJurisdiction)
      .exec(GetUserProfile.SearchAllUsers)
      .exec(elasticsearch.ElasticSearchGetVaryingSizes)
      .exec(elasticsearch.ElasticSearchWorkbasket)
    }

  val CaseFileView = scenario("Case File View scenario")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(casefileview.S2SLogin)
      .exec(casefileview.idamLogin)
      .exec(casefileview.caseDocUpload)
      .exec(casefileview.createCase)
      .exec(casefileview.caseFileViewPutCategories)
      .exec(casefileview.caseFileViewGet)
  }

  val DefinitionStore = scenario("CCD Definition Store scenario")
    .exitBlockOnFail {
      exec(_.set("env", s"${env}"))
      .exec(S2S.s2s("ccd_gw"))
      .feed(feedDivorceUserData)
      .exec(IdamLogin.GetIdamToken)
      .repeat(25) {
        feed(feedJurisdictions)
        .exec(ccddefinitionstore.CCD_DefinitionStoreJurisdictions)
      }
  }

	def simulationProfile(simulationType: String, userPerHourRate: Double, numberOfPipelineUsers: Double): Seq[OpenInjectionStep] = {
		val userPerSecRate = userPerHourRate / 3600
		simulationType match {
			case "perftest" =>
				if (debugMode == "off") {
					Seq(
						rampUsersPerSec(0.00) to (userPerSecRate) during (rampUpDurationMins.minutes),
						constantUsersPerSec(userPerSecRate) during (testDurationMins.minutes),
						rampUsersPerSec(userPerSecRate) to (0.00) during (rampDownDurationMins.minutes)
					)
				}
				else{
					Seq(atOnceUsers(1))
				}
			case "pipeline" =>
				Seq(rampUsers(numberOfPipelineUsers.toInt) during (2.minutes))
			case _ =>
				Seq(nothingFor(0))
		}
	}

  //defines the test assertions, based on the test type
  def assertions(simulationType: String): Seq[Assertion] = {
    simulationType match {
      case "perftest" =>
        if (debugMode == "off") {
          Seq(global.successfulRequests.percent.gte(95)
          )
        }
        else{
          Seq(global.successfulRequests.percent.gte(95)
          )
        }
      case "pipeline" =>
        Seq(global.successfulRequests.percent.gte(95),
            forAll.successfulRequests.percent.gte(90)
        )
      case _ =>
        Seq()
    }
  }

	setUp(
     //simulation for cdm-test-performance repo
      
      // SCENARIOS REMOVED FOR CCD DECENTRALISATION (INLINE WITH MASTER)
      //API_ET1CaseworkerCreateAndProgress.inject(simulationProfile(testType, etCaseworkerTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      //API_ET1SolicitorCreateAndProgress.inject(simulationProfile(testType, etCaseworkerTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      //API_STCreateCase.inject(simulationProfile(testType, stTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      //IACScenario.inject(simulationProfile(testType, iacTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      //ProbateScenario.inject(simulationProfile(testType, probateTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      
      // ET Scenarios for Decentralisation
      API_ET1CitizenCreate.inject(simulationProfile(testType, etCitizenTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_ET1SolicitorCreateProgressAndET3Response.inject(simulationProfile(testType, etCaseworkerTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_ETViewCaseAndEvents.inject(simulationProfile(testType, caseFileViewTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),

      // Civil (Unspecified) Scenarios
      API_CivilCreateAndProgressToDecisionOutcome.inject(simulationProfile(testType, civilTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_CivilCreateAndStayCase.inject(simulationProfile(testType, civilTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_CivilCreateAndSettleClaim.inject(simulationProfile(testType, civilTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_CivilCreateAndDiscontinueClaim.inject(simulationProfile(testType, civilTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_CivilCreateAndCaseProceedsOffline.inject(simulationProfile(testType, civilTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      
      API_ProbateCreateCase.inject(simulationProfile(testType, probateTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_CMCCreateCase.inject(simulationProfile(testType, cmcTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_IACCreateCase.inject(simulationProfile(testType, iacTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_FPLCreateCase.inject(simulationProfile(testType, fplTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      API_NFDCreateCase.inject(simulationProfile(testType, nfdTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      CaseActivityListScn.inject(simulationProfile(testType, caseActivityUsers, numberOfPipelineUsers)).pauses(pauseOption),
      CaseActivityScn.inject(simulationProfile(testType, caseActivityUsers, numberOfPipelineUsers)).pauses(pauseOption),
      CCDSearchView.inject(simulationProfile(testType, searchUsers, numberOfPipelineUsers)).pauses(pauseOption),
      CCDElasticSearch.inject(simulationProfile(testType, esUsers, numberOfPipelineUsers)).pauses(pauseOption),
      CaseFileView.inject(simulationProfile(testType, caseFileViewTargetPerHour, numberOfPipelineUsers)).pauses(pauseOption),
      DefinitionStore.inject(simulationProfile(testType, definitionStoreUsers, numberOfPipelineUsers)).pauses(pauseOption),
   )
    .protocols(httpProtocol)
    .assertions(assertions(testType))
    .maxDuration(75.minutes)

}