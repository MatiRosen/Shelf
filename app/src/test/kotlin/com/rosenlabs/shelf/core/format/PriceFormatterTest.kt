package com.rosenlabs.shelf.core.format

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class PriceFormatterTest {

    private val formatter = PriceFormatter()
    private val spanish = Locale.forLanguageTag("es-AR")
    private val english = Locale.US

    private fun ars(amount: String) = Money(BigDecimal(amount), Currency.ARS)

    @Test
    fun `pesos in Spanish use the peso sign and es-AR separators`() {
        assertEquals("$ 180.427,95", formatter.format(ars("180427.95"), spanish))
    }

    @Test
    fun `pesos in English say ARS, so the sign does not read as dollars`() {
        assertEquals("ARS 180,427.95", formatter.format(ars("180427.95"), english))
    }

    @Test
    fun `any Spanish locale formats like Argentina`() {
        assertEquals("$ 1.641,00", formatter.format(ars("1641"), Locale.forLanguageTag("es-ES")))
    }

    @Test
    fun `any other language formats like English`() {
        assertEquals("ARS 1,641.00", formatter.format(ars("1641"), Locale.GERMANY))
    }

    @Test
    fun `rounds half up to two decimals`() {
        assertEquals("ARS 14,167.58", formatter.format(ars("14167.583939698490325"), english))
        assertEquals("ARS 0.13", formatter.format(ars("0.125"), english))
        assertEquals("ARS 1,000,000.00", formatter.format(ars("999999.995"), english))
    }

    @Test
    fun `dollars say US$ in every language`() {
        val price = Money(BigDecimal("109.95"), Currency.USD)

        assertEquals("US$ 109,95", formatter.format(price, spanish))
        assertEquals("US$ 109.95", formatter.format(price, english))
    }
}
