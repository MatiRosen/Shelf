package com.rosenlabs.shelf.feature.exchangerate.domain.usecase

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.exchangerate.domain.model.BestBuyRatePolicy
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ExchangeRateRepository
import javax.inject.Inject
import kotlin.time.Clock

/** Fetches comparadolar's quotes, picks today's best buy rate and saves it. */
class RefreshExchangeRateUseCase @Inject constructor(
    private val repository: ExchangeRateRepository,
    private val policy: BestBuyRatePolicy,
    private val clock: Clock,
) {
    suspend operator fun invoke(): DataResult<Unit> =
        when (val quotes = repository.fetchQuotes()) {
            is DataResult.Failure -> quotes
            is DataResult.Success -> {
                val rate = policy.bestRate(quotes.value, clock.now())
                if (rate == null) DataResult.Failure(DataError.UNEXPECTED) else repository.save(rate)
            }
        }
}
