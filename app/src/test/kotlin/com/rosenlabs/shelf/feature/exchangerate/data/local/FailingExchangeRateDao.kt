package com.rosenlabs.shelf.feature.exchangerate.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** A DAO whose every write throws [failure], as Room does when the disk is full. */
class FailingExchangeRateDao(private val failure: Throwable) : ExchangeRateDao {

    override fun observeLatest(): Flow<ExchangeRateEntity?> = flowOf(null)

    override suspend fun upsert(rate: ExchangeRateEntity) = throw failure
}
