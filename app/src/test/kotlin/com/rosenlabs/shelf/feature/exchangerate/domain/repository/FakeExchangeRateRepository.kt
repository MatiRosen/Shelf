package com.rosenlabs.shelf.feature.exchangerate.domain.repository

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.exchangerate.domain.model.DollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

class FakeExchangeRateRepository : ExchangeRateRepository {

    val latest = MutableStateFlow<ExchangeRate.Live?>(null)
    var quotesResult: DataResult<List<DollarQuote>> = DataResult.Success(emptyList())

    /** What [save] answers. A failure saves nothing. */
    var saveResult: DataResult<Unit> = DataResult.Success(Unit)
    var fetchCount = 0
        private set

    /** How many times something started to collect [observeLatest]. */
    var latestSubscriptions = 0
        private set

    override fun observeLatest(): Flow<ExchangeRate.Live?> = latest.onStart { latestSubscriptions++ }

    override suspend fun fetchQuotes(): DataResult<List<DollarQuote>> {
        fetchCount++
        return quotesResult
    }

    override suspend fun save(rate: ExchangeRate.Live): DataResult<Unit> {
        if (saveResult is DataResult.Success) latest.value = rate
        return saveResult
    }
}
