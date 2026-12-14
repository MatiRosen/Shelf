package com.rosenlabs.shelf.feature.exchangerate.domain.usecase

import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ReferenceRateProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The rate prices use: the last live rate, or the reference rate while no live rate was ever fetched. */
class ObserveExchangeRateUseCase @Inject constructor(
    private val repository: ExchangeRateRepository,
    private val referenceRateProvider: ReferenceRateProvider,
) {
    operator fun invoke(): Flow<ExchangeRate> =
        repository.observeLatest().map { it ?: referenceRateProvider.referenceRate() }
}
