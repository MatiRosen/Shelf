package com.rosenlabs.shelf.feature.exchangerate.domain

import com.rosenlabs.shelf.core.domain.DataResult
import kotlinx.coroutines.flow.Flow

/**
 * Where the dollar rate comes from: comparadolar's quotes, and the last rate the app picked.
 *
 * [observeLatest] follows the Observer pattern (https://refactoring.guru/es/design-patterns/observer): the screens
 * subscribe to the saved rate and are told when a refresh replaces it.
 */
interface ExchangeRateRepository {

    /** The last live rate saved, or null if none was ever saved. */
    fun observeLatest(): Flow<ExchangeRate.Live?>

    /** Every provider's quote, from the network. */
    suspend fun fetchQuotes(): DataResult<List<DollarQuote>>

    suspend fun save(rate: ExchangeRate.Live)
}
