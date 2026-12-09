package com.liquidglass.calculator

import com.liquidglass.calculator.data.CurrencyRepository
import com.liquidglass.calculator.data.CurrencyState
import com.liquidglass.calculator.engine.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers [CurrencyRepository.parseCachedRates] and the failed-refresh state
 * transition exposed to the UI. No test touches the public currency-rate
 * service: the cache inputs are inline JSON strings.
 */
class CurrencyRepositoryTest {

    private val defaults = UnitConverter.defaultCurrencies

    @Test
    fun nullCacheFallsBackToDefaults() {
        assertEquals(defaults, CurrencyRepository.parseCachedRates(null))
    }

    @Test
    fun blankCacheFallsBackToDefaults() {
        assertEquals(defaults, CurrencyRepository.parseCachedRates(""))
        assertEquals(defaults, CurrencyRepository.parseCachedRates("   "))
    }

    @Test
    fun malformedCacheFallsBackToDefaults() {
        assertEquals(defaults, CurrencyRepository.parseCachedRates("{not json"))
        assertEquals(defaults, CurrencyRepository.parseCachedRates("{"))
        assertEquals(defaults, CurrencyRepository.parseCachedRates("[1, 2, 3]"))
        assertEquals(defaults, CurrencyRepository.parseCachedRates("42"))
    }

    @Test
    fun emptyObjectKeepsDefaults() {
        assertEquals(defaults, CurrencyRepository.parseCachedRates("{}"))
    }

    @Test
    fun validCachedValuesOverrideDefaults() {
        val parsed = CurrencyRepository.parseCachedRates("""{"EUR": 0.95, "JPY": 160.0}""")
        assertEquals(0.95, parsed.getValue("EUR"), 1e-9)
        assertEquals(160.0, parsed.getValue("JPY"), 1e-9)
        assertEquals(defaults.getValue("GBP"), parsed.getValue("GBP"), 1e-9)
        assertEquals(defaults.getValue("USD"), parsed.getValue("USD"), 1e-9)
        assertEquals(defaults.size, parsed.size)
    }

    @Test
    fun unknownCachedCodesAreIgnored() {
        val parsed = CurrencyRepository.parseCachedRates("""{"XXX": 5.0, "EUR": 0.95}""")
        assertFalse(parsed.containsKey("XXX"))
        assertEquals(0.95, parsed.getValue("EUR"), 1e-9)
        assertEquals(defaults.size, parsed.size)
    }

    @Test
    fun nonPositiveCachedValuesAreIgnored() {
        val parsed = CurrencyRepository.parseCachedRates("""{"EUR": 0.0, "GBP": -1.0, "JPY": 160.0}""")
        assertEquals(defaults.getValue("EUR"), parsed.getValue("EUR"), 1e-9)
        assertEquals(defaults.getValue("GBP"), parsed.getValue("GBP"), 1e-9)
        assertEquals(160.0, parsed.getValue("JPY"), 1e-9)
    }

    @Test
    fun nonNumericCachedValuesAreIgnored() {
        val parsed = CurrencyRepository.parseCachedRates("""{"EUR": "abc", "JPY": 160.0}""")
        assertEquals(defaults.getValue("EUR"), parsed.getValue("EUR"), 1e-9)
        assertEquals(160.0, parsed.getValue("JPY"), 1e-9)
    }

    @Test
    fun mixedValidAndInvalidCacheEntries() {
        val parsed = CurrencyRepository.parseCachedRates(
            """{"EUR": 0.95, "XXX": 5.0, "GBP": 0, "JPY": "bad", "INR": 84.0}"""
        )
        assertEquals(0.95, parsed.getValue("EUR"), 1e-9)
        assertEquals(defaults.getValue("GBP"), parsed.getValue("GBP"), 1e-9)
        assertEquals(defaults.getValue("JPY"), parsed.getValue("JPY"), 1e-9)
        assertFalse(parsed.containsKey("XXX"))
        assertEquals(84.0, parsed.getValue("INR"), 1e-9)
        assertEquals(defaults.size, parsed.size)
    }

    @Test
    fun failedRefreshKeepsCachedRates() {
        val cached = CurrencyRepository.parseCachedRates("""{"EUR": 0.95, "JPY": 160.0}""")
        val before = CurrencyState(
            rates = cached,
            lastUpdatedMillis = 123L,
            isLive = true,
            isRefreshing = true
        )
        val after = before.withFailedRefresh()
        assertEquals(cached, after.rates)
        assertEquals(123L, after.lastUpdatedMillis)
        assertTrue(after.isLive)
        assertFalse(after.isRefreshing)
        assertEquals("Offline — using cached rates", after.statusMessage)
    }

    @Test
    fun failedRefreshKeepsDefaultRates() {
        val before = CurrencyState(isRefreshing = true)
        val after = before.withFailedRefresh()
        assertEquals(defaults, after.rates)
        assertFalse(after.isRefreshing)
        assertEquals("Offline — using cached rates", after.statusMessage)
    }
}
