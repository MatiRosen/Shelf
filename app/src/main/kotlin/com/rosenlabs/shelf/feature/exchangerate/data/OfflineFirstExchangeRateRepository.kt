package com.rosenlabs.shelf.feature.exchangerate.data

import android.database.sqlite.SQLiteException
import com.rosenlabs.shelf.core.dispatchers.IoDispatcher
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.network.networkResult
import com.rosenlabs.shelf.feature.exchangerate.data.local.ExchangeRateDao
import com.rosenlabs.shelf.feature.exchangerate.data.remote.ComparaDolarApi
import com.rosenlabs.shelf.feature.exchangerate.domain.model.DollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ExchangeRateRepository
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

    /** A write Room refuses (a full disk) is an unexpected error, like a failed product refresh. */
    override suspend fun save(rate: ExchangeRate.Live): DataResult<Unit> =
        try {
            dao.upsert(rate.toEntity())
            DataResult.Success(Unit)
        } catch (expected: SQLiteException) {
            DataResult.Failure(DataError.UNEXPECTED)
        }
}
