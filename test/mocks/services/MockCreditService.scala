/*
 * Copyright 2023 HM Revenue & Customs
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

package mocks.services

import models.creditsandrefunds.CreditsModel
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import services.CreditService
import testUtils.UnitSpec

trait MockCreditService extends UnitSpec with BeforeAndAfterEach {

  lazy val mockCreditService: CreditService = mock(classOf[CreditService])

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockCreditService)
  }

  val creditsModel: CreditsModel = CreditsModel(availableCreditForRepayment = BigDecimal(1_000),
    allocatedCreditForFutureCharges = BigDecimal(0),
    unallocatedCredit = BigDecimal(0),
    totalCredit = BigDecimal(1_000),
    firstPendingAmountRequested = None,
    secondPendingAmountRequested = None,
    transactions = List.empty)
  
}
