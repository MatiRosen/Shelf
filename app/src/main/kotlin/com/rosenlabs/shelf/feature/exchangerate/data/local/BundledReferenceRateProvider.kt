package com.rosenlabs.shelf.feature.exchangerate.data.local

import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ReferenceRateProvider
import java.math.BigDecimal
import javax.inject.Inject

/**
 * The reference rate that ships with the app: ARS 1650 per dollar (the user's decision of 2026-12-13).
 *
 * Strategy pattern (https://refactoring.guru/es/design-patterns/strategy): see [ReferenceRateProvider].
 */
class BundledReferenceRateProvider @Inject constructor() : ReferenceRateProvider {

    override fun referenceRate(): ExchangeRate.Reference = ExchangeRate.Reference(ARS_PER_USD)

    private companion object {
        val ARS_PER_USD = BigDecimal("1650")
    }
}
