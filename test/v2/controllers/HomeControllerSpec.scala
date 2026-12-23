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

package v2.controllers

import connectors.ITSAStatusConnector
import enums.{MTDIndividual, MTDPrimaryAgent}
import mocks.auth.MockAuthActions
import mocks.services.*
import models.{BalanceDetails, DocumentDetail, FinancialDetail, FinancialDetailsModel, SubItem}
import play.api
import play.api.Application
import play.api.http.Status.SEE_OTHER
import play.api.test.Helpers.{defaultAwaitTimeout, redirectLocation, status}
import services.*
import testUtils.TestSupport

import java.time.{LocalDate, Month}

class HomeControllerSpec extends TestSupport
with MockAuthActions
with MockNextUpdatesService
with MockFinancialDetailsService
with MockWhatYouOweService
with MockPenaltyDetailsService
with MockCreditService {

  override lazy val app: Application = applicationBuilderWithAuthBindings
    .overrides(
      api.inject.bind[ITSAStatusConnector].toInstance(mockItsaStatusConnector),
      api.inject.bind[DateServiceInterface].toInstance(mockDateServiceInterface),
      api.inject.bind[FinancialDetailsService].toInstance(mockFinancialDetailsService),
      api.inject.bind[WhatYouOweService].toInstance(mockWhatYouOweService),
      api.inject.bind[PenaltyDetailsService].toInstance(mockPenaltyDetailsService),
      api.inject.bind[CreditService].toInstance(mockCreditService),
    ).build()

  lazy val testController = app.injector.instanceOf[HomeController]

  val fakeRequestIndividual = fakeGetRequestBasedOnMTDUserType(MTDIndividual)
  val fakeRequestAgent = fakeGetRequestBasedOnMTDUserType(MTDPrimaryAgent)

  val nextPaymentYear: String = "2027"
  val nextPaymentDate: LocalDate = LocalDate.of(nextPaymentYear.toInt, Month.JANUARY, 31)

  def financialDetails(transactionType: String*) = {
    transactionType.map(transaction => {
      FinancialDetailsModel(
        balanceDetails = BalanceDetails(1.00, 2.00, 0.00, 3.00, None, None, None, None, None, None, None, None),
        documentDetails = List(DocumentDetail(nextPaymentYear.toInt, "testId", Some("ITSA- POA 1"), Some("documentText"), 1000.00, 0, LocalDate.of(2026, 3, 29),
          documentDueDate = Some(LocalDate.of(2027, 1, 31)))),
        financialDetails = List(FinancialDetail(taxYear = nextPaymentYear, mainType = Some("SA Payment on Account 1"),
          mainTransaction = Some(transaction), transactionId = Some("testId"),
          items = Some(Seq(SubItem(dueDate = Some(nextPaymentDate)))))))
    }
    ).toList
  }
  "show" when {
    "user is authenticated individual" should {
      "redirect to handle your tasks page" in {
        setupMockSuccess(MTDIndividual)
        mockSingleBusinessIncomeSource()

        val result = testController.show(None)(fakeRequestIndividual)

        status(result) shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(v2.controllers.newHomePage.routes.HandleYourTasksController.show().url)
      }
    }
    "user is authenticated agent" should {
      "redirect to handle your tasks page" in {
        setupMockSuccess(MTDPrimaryAgent)
        mockSingleBusinessIncomeSource()

        val result = testController.showAgent(None)(fakeRequestAgent)

        status(result) shouldBe SEE_OTHER
        redirectLocation(result) shouldBe Some(v2.controllers.newHomePage.routes.HandleYourTasksController.showAgent().url)
      }
    }
  }
}
