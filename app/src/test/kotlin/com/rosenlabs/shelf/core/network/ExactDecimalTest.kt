package com.rosenlabs.shelf.core.network

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ExactDecimalTest {

    @Test
    fun `keeps the decimals a price was written with`() {
        assertEquals(BigDecimal("109.95"), 109.95.toExactDecimal())
    }

    @Test
    fun `a whole number has no decimals`() {
        assertEquals(BigDecimal("1641"), 1641.0.toExactDecimal())
        assertEquals(BigDecimal("1000"), 1000.0.toExactDecimal())
    }

    @Test
    fun `keeps every decimal of a long rate`() {
        assertEquals(BigDecimal("1782.0860301507535"), 1782.0860301507535.toExactDecimal())
    }

    @Test
    fun `zero is zero`() {
        assertEquals(BigDecimal("0"), 0.0.toExactDecimal())
    }
}
