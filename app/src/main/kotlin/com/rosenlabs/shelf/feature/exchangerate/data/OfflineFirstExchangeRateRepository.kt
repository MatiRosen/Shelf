package com.rosenlabs.shelf.feature.exchangerate.data

import com.rosenlabs.shelf.core.dispatchers.IoDispatcher
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.network.networkResult
import com.rosenlabs.shelf.feature.exchangerate.domain.DollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.ExchangeRateRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Reads quotes from comparadolar and keeps the chosen rate in Room, which the app observes.
 *
 * Repository pattern (Martin Fowler, Patterns of Enterprise Application Architecture), see docs/design-patterns.md.
 */
class OfflineFirstExchangeRateRepository @Inject constructor(
    private val api: ComparaDolarApi,
    private val dao: ExchangeRateDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ExchangeRateRepository {

    override fun observeLatest(): Flow<ExchangeRate.Live?> = dao.observeLatest().map { it?.toDomain() }

    override suspend fun fetchQuotes(): DataResult<List<DollarQuote>> =
        networkResult(ioDispatcher) { api.usdQuotes().map { it.toDomain() } }

    override suspend fun save(rate: ExchangeRate.Live) = dao.upsert(rate.toEntity())
}
