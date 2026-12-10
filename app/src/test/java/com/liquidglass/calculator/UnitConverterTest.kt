package com.liquidglass.calculator

import com.liquidglass.calculator.engine.UnitCategory
import com.liquidglass.calculator.engine.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class UnitConverterTest {
    private data class Example(
        val category: UnitCategory,
        val from: String,
        val to: String,
        val input: Double,
        val expected: Double
    )

    @Test
    fun physicalConversionsMatchKnownValuesAndRoundTrip() {
        val examples = listOf(
            Example(UnitCategory.LENGTH, "mi", "m", 1.0, 1609.344),
            Example(UnitCategory.WEIGHT, "lb", "kg", 1.0, 0.45359237),
            Example(UnitCategory.AREA, "ha", "sqm", 2.0, 20_000.0),
            Example(UnitCategory.VOLUME, "gal", "qt", 2.0, 8.0),
            Example(UnitCategory.SPEED, "kmh", "mps", 36.0, 10.0),
            Example(UnitCategory.TIME, "h", "min", 2.5, 150.0),
            Example(UnitCategory.DATA, "MiB", "KiB", 1.0, 1024.0),
            Example(UnitCategory.ENERGY, "Wh", "J", 1.0, 3600.0),
            Example(UnitCategory.PRESSURE, "atm", "kPa", 1.0, 101.325),
            Example(UnitCategory.ANGLE, "rad", "deg", PI, 180.0)
        )
        assertEquals(
            UnitCategory.entries.toSet() - setOf(UnitCategory.TEMPERATURE, UnitCategory.CURRENCY),
            examples.map { it.category }.toSet()
        )
        for (example in examples) assertConversion(example)
    }

    @Test
    fun temperatureConversionUsesScaleOffsetsAtKnownPoints() {
        assertConversion(Example(UnitCategory.TEMPERATURE, "C", "F", -40.0, -40.0))
        assertConversion(Example(UnitCategory.TEMPERATURE, "K", "C", 0.0, -273.15))
        assertConversion(Example(UnitCategory.TEMPERATURE, "C", "R", 0.0, 491.67))
    }

    @Test
    fun currencyConversionUsesOfflineFixtureRatesInBothDirections() {
        // Deliberately synthetic numbers, not current or cached exchange rates.
        val rates = mapOf("EUR" to 2.0, "JPY" to 8.0)
        assertConversion(Example(UnitCategory.CURRENCY, "EUR", "JPY", 3.0, 12.0), rates)
    }

    private fun assertConversion(
        example: Example,
        rates: Map<String, Double> = UnitConverter.defaultCurrencies
    ) {
        val units = UnitConverter.unitsFor(example.category, rates)
        val from = units.first { it.id == example.from }
        val to = units.first { it.id == example.to }
        val label = "${example.category}: ${from.id} to ${to.id}"
        val converted = UnitConverter.convert(example.input, example.category, from, to)
        assertEquals(label, example.expected, converted, 1e-9)
        assertEquals(
            "$label round trip",
            example.input,
            UnitConverter.convert(converted, example.category, to, from),
            1e-9
        )
    }
}
