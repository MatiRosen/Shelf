package com.rosenlabs.shelf.feature.exchangerate.domain

import com.rosenlabs.shelf.core.domain.DataResult
import kotlinx.coroutines.flow.Flow

/** Where the dollar rate comes from: comparadolar's quotes, and the last rate the app picked. */
interface ExchangeRateRepository {

    /** The last live rate saved, or null if none was ever saved. */
    fun observeLatest(): Flow<ExchangeRate.Live?>

    /** Every provider's quote, from the network. */
    suspend fun fetchQuotes(): DataResult<List<DollarQuote>>

    suspend fun save(rate: ExchangeRate.Live)
}
