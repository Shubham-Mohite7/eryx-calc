package com.liquidglass.calculator

import com.liquidglass.calculator.data.CurrencyRepository
import com.liquidglass.calculator.data.CurrencyState
import com.liquidglass.calculator.engine.UnitConverter
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyRepositoryTest {

    private val repo = CurrencyRepository()

    @Test
    fun parseCachedRatesFallsBackToDefaultsOnNullBlankOrMalformedJson() {
        val expected = UnitConverter.defaultCurrencies

        assertEquals(expected, repo.parseCachedRates(null))
        assertEquals(expected, repo.parseCachedRates(""))
        assertEquals(expected, repo.parseCachedRates("   \n\t  "))
        assertEquals(expected, repo.parseCachedRates("{not-valid-json"))
        assertEquals(expected, repo.parseCachedRates("[1, 2, 3]"))
    }

    @Test
    fun parseCachedRatesOverridesValidKnownRatesAndIgnoresUnknownOrNonPositive() {
        val json = """
            {
              "EUR": 0.95,
              "INR": 86.25,
              "GBP": 0.0,
              "JPY": -145.0,
              "CAD": "not-a-number",
              "XYZ": 12.34
            }
        """.trimIndent()

        val parsed = repo.parseCachedRates(json)

        assertEquals(0.95, parsed["EUR"]!!, 1e-9)
        assertEquals(86.25, parsed["INR"]!!, 1e-9)
        assertEquals(UnitConverter.defaultCurrencies["GBP"]!!, parsed["GBP"]!!, 1e-9)
        assertEquals(UnitConverter.defaultCurrencies["JPY"]!!, parsed["JPY"]!!, 1e-9)
        assertEquals(UnitConverter.defaultCurrencies["CAD"]!!, parsed["CAD"]!!, 1e-9)
        assertFalse(parsed.containsKey("XYZ"))
        assertEquals(UnitConverter.defaultCurrencies.size, parsed.size)
    }

    @Test
    fun failedLiveRefreshPreservesLastUsableRatesInUiState() = runBlocking {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val acceptThread = thread(isDaemon = true) {
            try {
                server.accept().use { socket ->
                    socket.getOutputStream().write(
                        "HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\n\r\n".toByteArray()
                    )
                }
            } catch (_: Exception) {
            }
        }

        try {
            val offlineRepo = CurrencyRepository(
                endpointUrl = "http://127.0.0.1:${server.localPort}/latest"
            )
            val cachedRates = offlineRepo.parseCachedRates("""{"EUR": 0.91, "INR": 84.5}""")
            val initialState = CurrencyState(
                rates = cachedRates,
                lastUpdatedMillis = 1_700_000_000_000L,
                isLive = true,
                isRefreshing = true
            )

            val result = offlineRepo.fetchLiveRates()
            assertTrue(result.isFailure)

            val nextState = offlineRepo.applyRefreshResult(initialState, result)
            assertEquals(cachedRates, nextState.rates)
            assertEquals(0.91, nextState.rates["EUR"]!!, 1e-9)
            assertEquals(84.5, nextState.rates["INR"]!!, 1e-9)
            assertEquals(1_700_000_000_000L, nextState.lastUpdatedMillis)
            assertTrue(nextState.isLive)
            assertFalse(nextState.isRefreshing)
            assertEquals(CurrencyRepository.OFFLINE_STATUS_MESSAGE, nextState.statusMessage)
        } finally {
            server.close()
            acceptThread.join(1000)
        }
    }

    @Test
    fun failedLiveRefreshPreservesDefaultRatesWhenNoCacheExists() {
        val defaultState = CurrencyState(
            rates = UnitConverter.defaultCurrencies,
            lastUpdatedMillis = 0L,
            isLive = false,
            isRefreshing = true
        )

        val nextState = repo.applyRefreshResult(
            defaultState,
            Result.failure(IllegalStateException("Network unavailable"))
        )

        assertEquals(UnitConverter.defaultCurrencies, nextState.rates)
        assertEquals(0L, nextState.lastUpdatedMillis)
        assertFalse(nextState.isLive)
        assertFalse(nextState.isRefreshing)
        assertEquals(CurrencyRepository.OFFLINE_STATUS_MESSAGE, nextState.statusMessage)
    }
}
