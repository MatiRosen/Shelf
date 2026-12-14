package com.rosenlabs.shelf.feature.exchangerate.domain.repository

import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate

/**
 * The rate prices use while no live rate was ever fetched.
 *
 * Strategy pattern (https://refactoring.guru/es/design-patterns/strategy): today the value ships with the app
 * (`BundledReferenceRateProvider`); a remotely configured source can replace it by changing one binding, without
 * touching the use cases or the UI. See the reference rate decision in the Brain.
 */
fun interface ReferenceRateProvider {
    fun referenceRate(): ExchangeRate.Reference
}
