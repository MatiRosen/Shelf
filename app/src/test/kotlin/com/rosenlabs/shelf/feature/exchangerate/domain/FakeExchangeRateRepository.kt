package com.rosenlabs.shelf.feature.exchangerate.domain

import com.rosenlabs.shelf.core.domain.DataResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeExchangeRateRepository : ExchangeRateRepository {

    val latest = MutableStateFlow<ExchangeRate.Live?>(null)
    var quotesResult: DataResult<List<DollarQuote>> = DataResult.Success(emptyList())
    var fetchCount = 0
        private set

    override fun observeLatest(): Flow<ExchangeRate.Live?> = latest

    override suspend fun fetchQuotes(): DataResult<List<DollarQuote>> {
        fetchCount++
        return quotesResult
    }

    override suspend fun save(rate: ExchangeRate.Live) {
        latest.value = rate
    }
}
