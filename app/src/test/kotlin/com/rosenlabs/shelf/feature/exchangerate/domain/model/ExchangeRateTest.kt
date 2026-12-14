package com.rosenlabs.shelf.feature.exchangerate.domain.model

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ExchangeRateTest {

    @Test
    fun `a dollar price converts to pesos exactly`() {
        val rate = ExchangeRate.Reference(BigDecimal("1641"))

        assertEquals(
            Money(BigDecimal("180427.95"), Currency.ARS),
            rate.toArs(Money(BigDecimal("109.95"), Currency.USD)),
        )
    }

    @Test
    fun `the conversion keeps every decimal of the rate`() {
        val rate = ExchangeRate.Reference(BigDecimal("1782.0860301507535"))

        assertEquals(
            Money(BigDecimal("14167.583939698490325"), Currency.ARS),
            rate.toArs(Money(BigDecimal("7.95"), Currency.USD)),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `only dollars convert to pesos`() {
        ExchangeRate.Reference(BigDecimal("1641")).toArs(Money(BigDecimal.ONE, Currency.ARS))
    }
}
