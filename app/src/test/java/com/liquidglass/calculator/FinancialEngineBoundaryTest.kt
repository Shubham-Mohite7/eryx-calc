package com.liquidglass.calculator

import com.liquidglass.calculator.engine.CompoundResult
import com.liquidglass.calculator.engine.DiscountResult
import com.liquidglass.calculator.engine.EmiResult
import com.liquidglass.calculator.engine.FinancialEngine
import com.liquidglass.calculator.engine.GstResult
import com.liquidglass.calculator.engine.TipSplitResult
import org.junit.Assert.assertEquals
import org.junit.Test

class FinancialEngineBoundaryTest {

    @Test
    fun zeroInterestEmiDividesPrincipalAcrossPayments() {
        val result = FinancialEngine.calculateEmi(1_000.0, 0.0, 3)
        assertEquals(333.3333333333, result.monthlyEmi, 1e-8)
        assertEquals(0.0, result.totalInterest, 0.0)
        assertEquals(1_000.0, result.totalPayment, 0.0)
        assertEquals(1.0, result.principalShare, 0.0)
    }

    @Test
    fun nonPositivePrincipalOrTenureReturnsZeroEmi() {
        val zero = EmiResult(0.0, 0.0, 0.0, 0.0)
        assertEquals(zero, FinancialEngine.calculateEmi(0.0, 5.0, 12))
        assertEquals(zero, FinancialEngine.calculateEmi(-100.0, 5.0, 12))
        assertEquals(zero, FinancialEngine.calculateEmi(100.0, 5.0, 0))
        assertEquals(zero, FinancialEngine.calculateEmi(100.0, 5.0, -1))
    }

    @Test
    fun zeroGstRateLeavesInclusiveAndExclusiveAmountsUnchanged() {
        val noTax = GstResult(125.0, 0.0, 0.0, 0.0, 125.0)
        assertEquals(noTax, FinancialEngine.calculateGst(125.0, 0.0, isInclusive = false))
        assertEquals(noTax, FinancialEngine.calculateGst(125.0, 0.0, isInclusive = true))
    }

    @Test
    fun nonPositiveGstAmountOrNegativeRateReturnsZeroBreakdown() {
        val zero = GstResult(0.0, 0.0, 0.0, 0.0, 0.0)
        assertEquals(zero, FinancialEngine.calculateGst(0.0, 18.0, isInclusive = false))
        assertEquals(zero, FinancialEngine.calculateGst(-10.0, 18.0, isInclusive = true))
        assertEquals(zero, FinancialEngine.calculateGst(125.0, -1.0, isInclusive = false))
    }

    @Test
    fun discountsBelowZeroDoNotRaisePricesAndDiscountsAboveOneHundredLeaveNothingToTax() {
        val noDiscount = DiscountResult(80.0, 0.0, 80.0, 0.0, 80.0)
        val free = DiscountResult(80.0, 80.0, 0.0, 0.0, 0.0)
        assertEquals(noDiscount, FinancialEngine.calculateDiscount(80.0, 0.0))
        assertEquals(noDiscount, FinancialEngine.calculateDiscount(80.0, -10.0))
        assertEquals(free, FinancialEngine.calculateDiscount(80.0, 100.0, taxPercent = 25.0))
        assertEquals(free, FinancialEngine.calculateDiscount(80.0, 125.0, taxPercent = 25.0))
    }

    @Test
    fun zeroOrNegativeTipStillSplitsTheBill() {
        val noTip = TipSplitResult(0.0, 90.0, 30.0, 0.0)
        assertEquals(noTip, FinancialEngine.calculateTipSplit(90.0, 0.0, 3))
        assertEquals(noTip, FinancialEngine.calculateTipSplit(90.0, -10.0, 3))
    }

    @Test
    fun nonPositiveBillOrPartySizeReturnsZeroSplit() {
        val zero = TipSplitResult(0.0, 0.0, 0.0, 0.0)
        assertEquals(zero, FinancialEngine.calculateTipSplit(0.0, 10.0, 3))
        assertEquals(zero, FinancialEngine.calculateTipSplit(-90.0, 10.0, 3))
        assertEquals(zero, FinancialEngine.calculateTipSplit(90.0, 10.0, 0))
        assertEquals(zero, FinancialEngine.calculateTipSplit(90.0, 10.0, -1))
    }

    @Test
    fun zeroCompoundRateAddsContributionsWithoutInterest() {
        val expected = CompoundResult(560.0, 560.0, 0.0)
        assertEquals(expected, FinancialEngine.calculateCompoundInterest(500.0, 10.0, 0.0, 0.5))
    }

    @Test
    fun nonPositiveCompoundDurationOrNoFundingReturnsZeroProjection() {
        val zero = CompoundResult(0.0, 0.0, 0.0)
        assertEquals(zero, FinancialEngine.calculateCompoundInterest(500.0, 10.0, 4.0, 0.0))
        assertEquals(zero, FinancialEngine.calculateCompoundInterest(500.0, 10.0, 4.0, -1.0))
        assertEquals(zero, FinancialEngine.calculateCompoundInterest(0.0, 0.0, 4.0, 1.0))
    }
}
