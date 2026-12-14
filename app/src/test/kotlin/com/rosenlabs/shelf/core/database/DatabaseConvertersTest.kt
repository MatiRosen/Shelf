package com.rosenlabs.shelf.core.database

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class DatabaseConvertersTest {

    private val converters = DatabaseConverters()

    @Test
    fun `amounts are stored as exact text`() {
        assertEquals("1782.0860301507535", converters.bigDecimalToText(BigDecimal("1782.0860301507535")))
        assertEquals(BigDecimal("1782.0860301507535"), converters.textToBigDecimal("1782.0860301507535"))
    }

    @Test
    fun `whole amounts are stored without an exponent`() {
        assertEquals("1000", converters.bigDecimalToText(BigDecimal("1E+3")))
    }

    @Test
    fun `instants round-trip through epoch milliseconds`() {
        val instant = Instant.parse("2026-12-13T05:57:03.814Z")

        assertEquals(instant, converters.epochMillisToInstant(converters.instantToEpochMillis(instant)))
    }
}
