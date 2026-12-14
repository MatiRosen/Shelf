package com.rosenlabs.shelf.feature.exchangerate.domain.repository

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.exchangerate.domain.model.DollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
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

    /** Keeps [rate] as the latest. A rate that cannot be stored is [DataError.UNEXPECTED]. */
    suspend fun save(rate: ExchangeRate.Live): DataResult<Unit>
}
