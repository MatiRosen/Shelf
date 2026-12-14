package com.rosenlabs.shelf.feature.exchangerate.data

import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class ExchangeRateEntityMappersTest {

    @Test
    fun `a live rate round-trips through its entity`() {
        val rate = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))

        assertEquals(rate, rate.toEntity().toDomain())
    }
}
