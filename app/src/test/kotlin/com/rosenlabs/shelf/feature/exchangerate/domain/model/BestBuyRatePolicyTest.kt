package com.rosenlabs.shelf.feature.exchangerate.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BestBuyRatePolicyTest {

    private val now = Instant.parse("2026-12-13T06:00:00Z")
    private val policy = BestBuyRatePolicy()

    private fun best(vararg quotes: DollarQuote) = policy.bestRate(quotes.toList(), now)

    private fun live(ask: String, provider: String) = ExchangeRate.Live(BigDecimal(ask), provider, now)

    @Test
    fun `takes the lowest ask`() {
        assertEquals(
            live("1641", "Balanz"),
            best(dollarQuote("nacion", "1655"), dollarQuote("balanz", "1641"), dollarQuote("ripio", "1699.59")),
        )
    }

    @Test
    fun `a tie goes to the provider whose name comes first`() {
        assertEquals(live("1650", "Cocos"), best(dollarQuote("uala", "1650"), dollarQuote("cocos", "1650")))
    }

    @Test
    fun `drops quotes that change slowly`() {
        assertEquals(
            live("1655", "Nacion"),
            best(dollarQuote("slow", "1600", slowChange = true), dollarQuote("nacion", "1655")),
        )
    }

    @Test
    fun `drops quotes marked stale`() {
        assertEquals(
            live("1641", "Balanz"),
            best(dollarQuote("banco-supervielle", "1575.5", stale = true), dollarQuote("balanz", "1641")),
        )
    }

    @Test
    fun `without a stale flag, a quote last seen 12 hours ago is stale`() {
        val old = dollarQuote("old", "1600", stale = null, lastSeenAt = now - 12.hours)
        val recent = dollarQuote("recent", "1620", stale = null, lastSeenAt = now - 11.hours - 59.minutes)

        assertEquals(live("1620", "Recent"), best(old, recent, dollarQuote("balanz", "1641")))
    }

    @Test
    fun `without a stale flag or a last seen time, a quote is stale`() {
        assertEquals(
            live("1641", "Balanz"),
            best(dollarQuote("unknown", "1600", stale = null, lastSeenAt = null), dollarQuote("balanz", "1641")),
        )
    }

    @Test
    fun `a stale flag set to false wins over an old last seen time`() {
        assertEquals(
            live("1600", "Steady"),
            best(
                dollarQuote("steady", "1600", stale = false, lastSeenAt = now - 30.hours),
                dollarQuote("balanz", "1641"),
            ),
        )
    }

    @Test
    fun `drops quotes without a link`() {
        assertEquals(
            live("1641", "Balanz"),
            best(
                dollarQuote("nolink", "1600", url = null),
                dollarQuote("blank", "1610", url = " "),
                dollarQuote("balanz", "1641"),
            ),
        )
    }

    @Test
    fun `drops quotes without a positive ask`() {
        assertEquals(
            live("1641", "Balanz"),
            best(
                dollarQuote("none", null),
                dollarQuote("zero", "0"),
                dollarQuote("negative", "-1"),
                dollarQuote("balanz", "1641"),
            ),
        )
    }

    @Test
    fun `drops comparadolar's blacklist by exact slug or name`() {
        assertEquals(
            live("1655", "Brubank-ultra"),
            best(
                dollarQuote("bbva", "1500"),
                dollarQuote("plus-wallet", "1510", name = "PlusCrypto"),
                dollarQuote("brubank-ultra", "1655"),
                dollarQuote("nacion", "1660"),
            ),
        )
    }

    @Test
    fun `drops quotes more than 15 percent away from the median`() {
        // Median (1600 + 1650) / 2 = 1625, band 243.75: 1000 is 625 away.
        assertEquals(
            live("1600", "B"),
            best(
                dollarQuote("a", "1000"),
                dollarQuote("b", "1600"),
                dollarQuote("c", "1650"),
                dollarQuote("d", "1700"),
            ),
        )
    }

    @Test
    fun `a quote exactly 15 percent away from the median stays`() {
        // Median 1000, band 150: 850 is exactly 150 away.
        assertEquals(
            live("850", "Low"),
            best(dollarQuote("low", "850"), dollarQuote("mid", "1000"), dollarQuote("high", "1150")),
        )
    }

    @Test
    fun `no rate when no quote can be trusted`() {
        assertNull(best())
        assertNull(best(dollarQuote("stale", "1641", stale = true)))
    }
}
