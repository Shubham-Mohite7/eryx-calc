package com.liquidglass.calculator

import com.liquidglass.calculator.engine.AngleMode
import com.liquidglass.calculator.engine.DecimalPrecisionMode
import com.liquidglass.calculator.engine.EvalResult
import com.liquidglass.calculator.engine.MathEngine
import java.math.BigDecimal
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEngineBoundaryTest {

    @Test
    fun inverseTrigReturnsAnglesInTheSelectedMode() {
        val cases = listOf(
            Triple("asin(1)", "sin⁻¹(1)", 90.0),
            Triple("asin(-1)", "sin⁻¹(-1)", -90.0),
            Triple("acos(-1)", "cos⁻¹(-1)", 180.0),
            Triple("acos(1)", "cos⁻¹(1)", 0.0),
            Triple("atan(-1)", "tan⁻¹(-1)", -45.0)
        )
        for (mode in AngleMode.entries) {
            for ((function, alias, degrees) in cases) {
                val expected = when (mode) {
                    AngleMode.DEG -> degrees
                    AngleMode.RAD -> degrees / 180.0 * PI
                    AngleMode.GRAD -> degrees / 180.0 * 200.0
                }
                for (expression in listOf(function, alias)) {
                    val result = MathEngine.evaluate(expression, angleMode = mode)
                    assertTrue("$expression in $mode should succeed, got $result", result is EvalResult.Success)
                    assertEquals("$expression in $mode", expected, (result as EvalResult.Success).doubleValue, 1e-10)
                }
            }
        }
    }

    @Test
    fun arcsineAndArccosineRejectInputsOutsideTheirDomain() {
        for (mode in AngleMode.entries) {
            for (function in listOf("asin", "acos")) {
                for (input in listOf("-1.000001", "1.000001")) {
                    val expression = "$function($input)"
                    assertEquals("$expression in $mode", EvalResult.Error("Domain error"),
                        MathEngine.evaluate(expression, angleMode = mode))
                }
            }
        }
    }

    @Test
    fun fixedPrecisionRoundsAtTheHalfCentBoundary() {
        val mode = DecimalPrecisionMode.FIXED_2
        assertEquals("1.00", MathEngine.formatNumber(BigDecimal("1.0049"), mode))
        assertEquals("1.01", MathEngine.formatNumber(BigDecimal("1.005"), mode))
        assertEquals("-1.01", MathEngine.formatNumber(BigDecimal("-1.005"), mode))
    }

    @Test
    fun automaticScientificNotationRoundsToNineSignificantDigits() {
        val mode = DecimalPrecisionMode.AUTO
        assertEquals("1.23456789E12", MathEngine.formatNumber(BigDecimal("1234567894999"), mode))
        assertEquals("1.2345679E12", MathEngine.formatNumber(BigDecimal("1234567895000"), mode))
    }
}
