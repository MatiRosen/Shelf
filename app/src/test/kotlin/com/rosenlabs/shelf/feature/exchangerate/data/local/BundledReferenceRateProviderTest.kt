package com.rosenlabs.shelf.feature.exchangerate.data.local

import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class BundledReferenceRateProviderTest {

    @Test
    fun `the reference rate is 1650 pesos per dollar`() {
        assertEquals(ExchangeRate.Reference(BigDecimal("1650")), BundledReferenceRateProvider().referenceRate())
    }
}
