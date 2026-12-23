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

package models.liabilityCalculation

import exceptions.MissingFieldException
import testUtils.TestSupport
import org.scalatest.matchers.should.Matchers
import play.api.libs.json.{JsError, JsSuccess, Json}

class CalculationSpec extends TestSupport with Matchers{

  "Calculation JSON format" should :
    "read and write an empty JSON object with all fields as None" in :
      val json = Json.obj()
      val expected = Calculation()

      json.validate[Calculation] shouldBe JsSuccess(expected)
      Json.toJson(expected) shouldBe json

    "read and write a Calculation populated with all provided nested models" in :
      val calculation = Calculation(
        partnerIncome = Some(PartnerIncome(BigDecimal("12500.50"))),
        giftAid = Some(GiftAid(grossGiftAidPayments = 1000, giftAidTax = BigDecimal("200.00"))),
        marriageAllowanceTransferredIn = Some(MarriageAllowanceTransferredIn(Some(BigDecimal("1260.00")))),
        studentLoans = Some(
          Seq(
            StudentLoan(
              planType = Some("plan1"),
              studentLoanTotalIncomeAmount = Some(BigDecimal("35000.00")),
              studentLoanChargeableIncomeAmount = Some(BigDecimal("12985.00")),
              studentLoanRepaymentAmount = Some(BigDecimal("1168.00")),
              studentLoanRepaymentAmountNetOfDeductions = Some(BigDecimal("1168.00")),
              studentLoanApportionedIncomeThreshold = Some(BigDecimal("22015.00")),
              studentLoanRate = Some(BigDecimal("9.0"))
            )
          )
        ),
        employmentAndPensionsIncome = Some(
          EmploymentAndPensionsIncome(
            totalPayeEmploymentAndLumpSumIncome = Some(BigDecimal("40000")),
            totalOccupationalPensionIncome = Some(BigDecimal("5000")),
            totalBenefitsInKind = Some(BigDecimal("1200"))
          )
        ),
        employmentExpenses = Some(EmploymentExpenses(Some(BigDecimal("312.00")))),
        stateBenefitsIncome = Some(
          StateBenefitsIncome(
            totalStateBenefitsIncome = Some(BigDecimal("10000")),
            totalStateBenefitsIncomeExcStatePensionLumpSum = Some(BigDecimal("9500"))
          )
        ),
        shareSchemesIncome = Some(ShareSchemesIncome(BigDecimal("2500.00"))),
        foreignIncome = Some(
          ForeignIncome(
            chargeableOverseasPensionsStateBenefitsRoyalties = Some(BigDecimal("1000")),
            chargeableAllOtherIncomeReceivedWhilstAbroad = Some(BigDecimal("2000")),
            overseasIncomeAndGains = Some(OverseasIncomeAndGains(BigDecimal("500"))),
            totalForeignBenefitsAndGifts = Some(BigDecimal("300"))
          )
        ),
        chargeableEventGainsIncome = Some(ChargeableEventGainsIncome(4000)),
        savingsAndGainsIncome = Some(
          SavingsAndGainsIncome(
            chargeableForeignSavingsAndGains = Some(150),
            totalUkSavingsAndGains = Some(850)
          )
        ),
        dividendsIncome = Some(
          DividendsIncome(
            totalUkDividends = Some(2000),
            chargeableForeignDividends = Some(500)
          )
        ),
        otherIncome = Some(OtherIncome(BigDecimal("750.25"))),
        incomeSummaryTotals = Some(
          IncomeSummaryTotals(
            totalSelfEmploymentProfit = Some(20000),
            totalPropertyProfit = Some(10000),
            totalUKOtherPropertyProfit = Some(6000),
            totalForeignPropertyProfit = Some(4000)
          )
        ),
        pensionSavingsTaxCharges = Some(
          PensionSavingsTaxCharges(
            totalPensionCharges = Some(BigDecimal("1500")),
            totalTaxPaid = Some(BigDecimal("300")),
            totalPensionChargesDue = Some(BigDecimal("1200"))
          )
        ),
        transitionProfit = Some(TransitionProfit(Some(BigDecimal("3000")))),
        highIncomeChildBenefitCharge = Some(
          HighIncomeChildBenefitCharge(
            adjustedNetIncome = BigDecimal("65000"),
            amountOfChildBenefitReceived = BigDecimal("1331.20"),
            incomeThreshold = BigDecimal("60000"),
            childBenefitChargeTaper = BigDecimal("200"),
            rate = 25.toShort,
            highIncomeChildBenefitCharge = BigDecimal("332.00")
          )
        ),
        pensionContributionReliefs = Some(
          PensionContributionReliefs(
            totalPensionContributionReliefs = BigDecimal("4000"),
            pensionContributionDetail = PensionContributionDetail(
              regularPensionContributions = Some(BigDecimal("3000")),
              oneOffPensionContributionsPaid = Some(BigDecimal("1000"))
            )
          )
        )
      )

      val json = Json.toJson(calculation)
      json.validate[Calculation] shouldBe JsSuccess(calculation)

  "PartnerIncome JSON format" should :
    "round-trip valid JSON" in :
      val model = PartnerIncome(BigDecimal("1234.56"))
      val json = Json.obj("totalPartnerIncome" -> 1234.56)

      json.validate[PartnerIncome] shouldBe JsSuccess(model)
      Json.toJson(model) shouldBe json

    "fail when required field is missing" in :
      Json.obj().validate[PartnerIncome] shouldBe a[JsError]

  "ChargeableEventGainsIncome JSON format" should :
    "round-trip valid JSON" in :
      val model = ChargeableEventGainsIncome(5000)
      val json = Json.obj("totalOfAllGains" -> 5000)

      json.validate[ChargeableEventGainsIncome] shouldBe JsSuccess(model)
      Json.toJson(model) shouldBe json

  "DividendsIncome JSON format" should :
    "read empty JSON as all None" in :
      Json.obj().validate[DividendsIncome] shouldBe JsSuccess(DividendsIncome())

    "round-trip populated JSON" in :
      val model = DividendsIncome(Some(1000), Some(200))
      val json = Json.obj("totalUkDividends" -> 1000, "chargeableForeignDividends" -> 200)

      json.validate[DividendsIncome] shouldBe JsSuccess(model)
      Json.toJson(model) shouldBe json

  "EmploymentAndPensionsIncome JSON format" should :
    "read empty JSON as all None" in :
      Json.obj().validate[EmploymentAndPensionsIncome] shouldBe JsSuccess(EmploymentAndPensionsIncome())

    "round-trip populated JSON" in :
      val model = EmploymentAndPensionsIncome(Some(100), Some(200), Some(300))
      val json = Json.toJson(model)
      json.validate[EmploymentAndPensionsIncome] shouldBe JsSuccess(model)

  "EmploymentExpenses JSON format" should :
    "read empty JSON and round-trip populated JSON" in :
      Json.obj().validate[EmploymentExpenses] shouldBe JsSuccess(EmploymentExpenses())

      val model = EmploymentExpenses(Some(BigDecimal("120.50")))
      Json.toJson(model).validate[EmploymentExpenses] shouldBe JsSuccess(model)

  "ForeignIncome and OverseasIncomeAndGains JSON format" should :
    "round-trip populated JSON" in :
      val model = ForeignIncome(
        chargeableOverseasPensionsStateBenefitsRoyalties = Some(BigDecimal("10")),
        chargeableAllOtherIncomeReceivedWhilstAbroad = Some(BigDecimal("20")),
        overseasIncomeAndGains = Some(OverseasIncomeAndGains(BigDecimal("30"))),
        totalForeignBenefitsAndGifts = Some(BigDecimal("40"))
      )
      Json.toJson(model).validate[ForeignIncome] shouldBe JsSuccess(model)

    "fail OverseasIncomeAndGains when gainAmount is missing" in :
      Json.obj().validate[OverseasIncomeAndGains] shouldBe a[JsError]

  "OtherIncome JSON format" should :
    "round-trip valid JSON" in :
      val model = OtherIncome(BigDecimal("99.99"))
      Json.obj("totalOtherIncome" -> 99.99).validate[OtherIncome] shouldBe JsSuccess(model)
      Json.toJson(model) shouldBe Json.obj("totalOtherIncome" -> 99.99)

  "GiftAid JSON format" should :
    "round-trip valid JSON" in :
      val model = GiftAid(500, BigDecimal("100.00"))
      val json = Json.obj("grossGiftAidPayments" -> 500, "giftAidTax" -> 100.00)

      json.validate[GiftAid] shouldBe JsSuccess(model)
      Json.toJson(model) shouldBe json

    "fail when required fields are missing" in :
      Json.obj().validate[GiftAid] shouldBe a[JsError]

  "IncomeSummaryTotals JSON format" should :
    "read empty JSON as all None and round-trip populated JSON" in :
      Json.obj().validate[IncomeSummaryTotals] shouldBe JsSuccess(IncomeSummaryTotals())

      val model = IncomeSummaryTotals(Some(1000), Some(2000), Some(1500), Some(500))
      Json.toJson(model).validate[IncomeSummaryTotals] shouldBe JsSuccess(model)

  "MarriageAllowanceTransferredIn JSON format" should :
    "read empty JSON as None and round-trip populated JSON" in :
      Json.obj().validate[MarriageAllowanceTransferredIn] shouldBe JsSuccess(MarriageAllowanceTransferredIn())

      val model = MarriageAllowanceTransferredIn(Some(BigDecimal("1260")))
      Json.toJson(model).validate[MarriageAllowanceTransferredIn] shouldBe JsSuccess(model)

  "SavingsAndGainsIncome JSON format" should :
    "read empty JSON and round-trip populated JSON" in :
      Json.obj().validate[SavingsAndGainsIncome] shouldBe JsSuccess(SavingsAndGainsIncome())

      val model = SavingsAndGainsIncome(Some(10), Some(20))
      Json.toJson(model).validate[SavingsAndGainsIncome] shouldBe JsSuccess(model)

  "ShareSchemesIncome JSON format" should :
    "round-trip valid JSON" in :
      val model = ShareSchemesIncome(BigDecimal("550.00"))
      Json.obj("totalIncome" -> 550.00).validate[ShareSchemesIncome] shouldBe JsSuccess(model)
      Json.toJson(model) shouldBe Json.obj("totalIncome" -> 550.00)

  "StateBenefitsIncome JSON format" should :
    "read empty JSON and round-trip populated JSON" in :
      Json.obj().validate[StateBenefitsIncome] shouldBe JsSuccess(StateBenefitsIncome())

      val model = StateBenefitsIncome(Some(BigDecimal("500")), Some(BigDecimal("400")))
      Json.toJson(model).validate[StateBenefitsIncome] shouldBe JsSuccess(model)

  "StudentLoan" should :
    "round-trip JSON format" in :
      val model = StudentLoan(
        planType = Some("plan2"),
        studentLoanTotalIncomeAmount = Some(BigDecimal("30000")),
        studentLoanChargeableIncomeAmount = Some(BigDecimal("2705")),
        studentLoanRepaymentAmount = Some(BigDecimal("243")),
        studentLoanRepaymentAmountNetOfDeductions = Some(BigDecimal("243")),
        studentLoanApportionedIncomeThreshold = Some(BigDecimal("27295")),
        studentLoanRate = Some(BigDecimal("9"))
      )
      Json.toJson(model).validate[StudentLoan] shouldBe JsSuccess(model)

    "return planType without the first character from planTypeActual" in :
      StudentLoan(planType = Some("plan1")).planTypeActual shouldBe "lan1"
      StudentLoan(planType = Some("01")).planTypeActual shouldBe "1"

    "throw MissingFieldException when planType is None" in :
      val ex = intercept[MissingFieldException]:
        StudentLoan(planType = None).planTypeActual
      ex.getMessage should include("Plan type")

    "return studentLoanRepaymentAmount from studentLoanRepaymentAmountActual" in :
      StudentLoan(studentLoanRepaymentAmount = Some(BigDecimal("150.00")))
        .studentLoanRepaymentAmountActual shouldBe BigDecimal("150.00")

    "throw MissingFieldException when studentLoanRepaymentAmount is None" in :
      val ex = intercept[MissingFieldException]:
        StudentLoan(studentLoanRepaymentAmount = None).studentLoanRepaymentAmountActual
      ex.getMessage should include("Student Loan Repayment Amount")

  "PensionSavingsTaxCharges JSON format" should :
    "read empty JSON and round-trip populated JSON" in :
      Json.obj().validate[PensionSavingsTaxCharges] shouldBe JsSuccess(PensionSavingsTaxCharges())

      val model = PensionSavingsTaxCharges(Some(BigDecimal("100")), Some(BigDecimal("20")), Some(BigDecimal("80")))
      Json.toJson(model).validate[PensionSavingsTaxCharges] shouldBe JsSuccess(model)

  "TransitionProfit JSON format" should :
    "read empty JSON and round-trip populated JSON" in :
      Json.obj().validate[TransitionProfit] shouldBe JsSuccess(TransitionProfit())

      val model = TransitionProfit(Some(BigDecimal("1200")))
      Json.toJson(model).validate[TransitionProfit] shouldBe JsSuccess(model)

  "HighIncomeChildBenefitCharge JSON format" should :
    "round-trip valid JSON" in :
      val model = HighIncomeChildBenefitCharge(
        adjustedNetIncome = BigDecimal("65000"),
        amountOfChildBenefitReceived = BigDecimal("1331.20"),
        incomeThreshold = BigDecimal("60000"),
        childBenefitChargeTaper = BigDecimal("200"),
        rate = 25.toShort,
        highIncomeChildBenefitCharge = BigDecimal("332.00")
      )
      Json.toJson(model).validate[HighIncomeChildBenefitCharge] shouldBe JsSuccess(model)

    "fail when required fields are missing" in :
      Json.obj().validate[HighIncomeChildBenefitCharge] shouldBe a[JsError]

  "PensionContributionReliefs and PensionContributionDetail JSON format" should :
    "round-trip valid JSON with both populated and None detail fields" in :
      val populated = PensionContributionReliefs(
        totalPensionContributionReliefs = BigDecimal("5000"),
        pensionContributionDetail = PensionContributionDetail(
          regularPensionContributions = Some(BigDecimal("4000")),
          oneOffPensionContributionsPaid = Some(BigDecimal("1000"))
        )
      )
      Json.toJson(populated).validate[PensionContributionReliefs] shouldBe JsSuccess(populated)

      val emptyDetails = PensionContributionReliefs(
        totalPensionContributionReliefs = BigDecimal("0"),
        pensionContributionDetail = PensionContributionDetail(None, None)
      )
      Json.toJson(emptyDetails).validate[PensionContributionReliefs] shouldBe JsSuccess(emptyDetails)
}
