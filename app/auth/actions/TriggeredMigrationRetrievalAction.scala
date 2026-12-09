/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package auth.actions

import auth.MtdItUser
import config.featureswitch.FeatureSwitching
import config.{AgentItvcErrorHandler, FrontendAppConfig, ItvcErrorHandler}
import connectors.IncomeTaxCalculationConnector
import controllers.BaseController
import enums.TaxYearSummary.CalculationRecord.LATEST
import models.admin.TriggeredMigration
import models.liabilityCalculation.{LiabilityCalculationError, LiabilityCalculationResponse}
import services.{CustomerFactsUpdateService, DateServiceInterface, ITSAStatusService, YearOfMigrationService}
import play.api.Logging
import play.api.mvc.{ActionRefiner, MessagesControllerComponents, Result}
import uk.gov.hmrc.auth.core.AffinityGroup.Agent
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class TriggeredMigrationRetrievalAction @Inject()(
                                                   frontendAppConfig: FrontendAppConfig,
                                                   ITSAStatusService: ITSAStatusService,
                                                   incomeTaxConnector: IncomeTaxCalculationConnector,
                                                   yearOfMigrationService: YearOfMigrationService,
                                                   dateService: DateServiceInterface,
                                                   customerFactsUpdateService: CustomerFactsUpdateService
                                                 )
                                                 (implicit val executionContext: ExecutionContext,
                                                  individualErrorHandler: ItvcErrorHandler,
                                                  agentErrorHandler: AgentItvcErrorHandler,
                                                  mcc: MessagesControllerComponents)
  extends BaseController with FeatureSwitching with Logging {

  override val appConfig: FrontendAppConfig = frontendAppConfig

  def apply(isTriggeredMigrationPage: Boolean): ActionRefiner[MtdItUser, MtdItUser] =
    new ActionRefiner[MtdItUser, MtdItUser] {
      implicit val executionContext: ExecutionContext = mcc.executionContext

      override protected def refine[A](request: MtdItUser[A]): Future[Either[Result, MtdItUser[A]]] = {
        implicit val req: MtdItUser[A] = request

        lazy val authAction: Future[Either[Result, MtdItUser[A]]] = {
          (request.incomeSources.isConfirmedUser, isTriggeredMigrationPage) match {
            case (true, false) => Future(Right(req))
            case (true, true) => Future(Left(redirectToHome(req.isAgent)))
            case (false, _) =>
              isItsaStatusVoluntaryOrMandated().flatMap {
                case Right(false) => confirmIneligibleUser(req, isTriggeredMigrationPage)
                case Left(errorResult) => {
                  Future(Left(showErrorPageBasedOnContext(req,"Error retrieving ITSA status during triggered migration retrieval - this could have triggered to prevent an infinite loop")))
                }
                case Right(true) =>
                  getYearOfMigration(req).flatMap { taxYearOpt =>
                    isCalculationCrystallised(req, taxYearOpt).flatMap {
                      case Right(true) => confirmIneligibleUser(req, isTriggeredMigrationPage)
                      case Right(false) =>
                        if (isTriggeredMigrationPage) {
                          Future.successful(Right(req))
                        } else {
                          Future.successful(
                            Left(Redirect(appConfig.triggeredMigrationCompleteStepsUrl(req.isAgent)))
                          )
                        }
                      case Left(errorResult) =>
                        Future.successful(Left(errorResult))
                    }
                  }
              }
          }
        }

        if (isEnabled(TriggeredMigration)) {
          authAction
        } else {
          Future(Right(req))
        }
      }
    }

  private def isCalculationCrystallised(req: MtdItUser[_], taxYearOpt: Option[String])(implicit hc: HeaderCarrier) = {

    def request(taxYear: String) =
      incomeTaxConnector.getCalculationResponse(
        mtditid = req.mtditid,
        nino = req.nino,
        taxYear = taxYear,
        calculationRecord = Some(LATEST)
      ).map {
        case calcError: LiabilityCalculationError if calcError.status == NO_CONTENT =>
          Right(false)
        case calcResponse: LiabilityCalculationResponse =>
          Right(calcResponse.metadata.isCalculationCrystallised)
        case _: LiabilityCalculationError =>
          Left(showErrorPageBasedOnContext(req, "Error retrieving liability calculation during triggered migration retrieval"))
      }

    taxYearOpt match {
      case Some(taxYear) =>
        request(taxYear)
      case None =>
        Future(Left(showErrorPageBasedOnContext(request = req, context = "yearOfMigrationNone")))
    }
  }

  private def isItsaStatusVoluntaryOrMandated()(implicit hc: HeaderCarrier, user: MtdItUser[_]): Future[Either[Result, Boolean]] = {
    def redirectBasedOnUser: Future[Either[Result, Boolean]] =
      Future(Left(Redirect(appConfig.homePageUrl(user.isAgent))))

    ITSAStatusService.getITSAStatusDetail(dateService.getCurrentTaxYear, futureYears = true, history = false).flatMap {
      itsaStatusList =>
        itsaStatusList.find(_.taxYear == dateService.getCurrentTaxYear.shortenTaxYearEnd) match {
          case Some(status) if status.itsaStatusDetails.exists(_.exists(_.isMandatedOrVoluntary)) => Future(Right(true))
          case Some(status) if status.itsaStatusDetails.exists(_.exists(!_.isMandatedOrVoluntary)) => Future(Right(false))
          case _ => itsaStatusList.find(_.taxYear == dateService.getCurrentTaxYear.nextYear.shortenTaxYearEnd) match {
            case Some(_) => {
              logger.warn("Error retrieving ITSA status - look out for potential loop [ITVC FE]")
              redirectBasedOnUser
            }
            case _ => Future(Left(showErrorPageBasedOnContext(user, "Error retrieving ITSA status during triggered migration retrieval - no current or next year status found")))
          }
        }
    }
  }

  private def showErrorPageBasedOnContext(request: MtdItUser[_], context: String): Result = {
    logger.error(context)

    (request.authUserDetails.affinityGroup, context) match {
      case (Some(Agent), "yearOfMigrationNone") => agentErrorHandler.showBadRequestError()(request)
      case (_, "yearOfMigrationNone") => individualErrorHandler.showBadRequestError()(request)
      case (Some(Agent), _) => agentErrorHandler.showInternalServerError()(request)
      case (_, _) => individualErrorHandler.showInternalServerError()(request)
    }
  }

  private def redirectToHome[A](isAgent: Boolean): Result = Redirect(appConfig.homePageUrl(isAgent))

  private def confirmIneligibleUser[A](req: MtdItUser[A], isTriggeredMigrationPage: Boolean)
                                      (implicit hc: HeaderCarrier): Future[Either[Result, MtdItUser[A]]] = {
    customerFactsUpdateService.updateCustomerFacts(req.mtditid).map {
      _ =>
        if (isTriggeredMigrationPage) {
          Left(redirectToHome(req.isAgent))
        } else {
          Right(req)
        }
    }
  }

  private def getYearOfMigration(req: MtdItUser[_])(implicit hc: HeaderCarrier): Future[Option[String]] = {
    yearOfMigrationService.getYearOfMigration(req.nino).map {
      yearOfMigration => yearOfMigration.yearOfMigrationEndYear
    }
  }
}
