package com.rosenlabs.shelf.feature.exchangerate.domain

import com.rosenlabs.shelf.core.domain.DataResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeExchangeRateRepository : ExchangeRateRepository {

    val latest = MutableStateFlow<ExchangeRate.Live?>(null)
    var quotesResult: DataResult<List<DollarQuote>> = DataResult.Success(emptyList())

    /** What [save] answers. A failure saves nothing. */
    var saveResult: DataResult<Unit> = DataResult.Success(Unit)
    var fetchCount = 0
        private set

    override fun observeLatest(): Flow<ExchangeRate.Live?> = latest

    override suspend fun fetchQuotes(): DataResult<List<DollarQuote>> {
        fetchCount++
        return quotesResult
    }

    override suspend fun save(rate: ExchangeRate.Live): DataResult<Unit> {
        if (saveResult is DataResult.Success) latest.value = rate
        return saveResult
    }
}
