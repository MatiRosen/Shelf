package com.rosenlabs.shelf.feature.exchangerate.domain.usecase

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.feature.exchangerate.domain.model.BestBuyRatePolicy
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.model.dollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class RefreshExchangeRateUseCaseTest {

    private val now = Instant.parse("2026-12-13T06:00:00Z")
    private val repository = FakeExchangeRateRepository()
    private val refresh = RefreshExchangeRateUseCase(repository, BestBuyRatePolicy(), FakeClock(now))

    @Test
    fun `saves the best rate with the time it was fetched`() = runTest {
        repository.quotesResult =
            DataResult.Success(listOf(dollarQuote("nacion", "1655"), dollarQuote("balanz", "1641")))

        assertEquals(DataResult.Success(Unit), refresh())
        assertEquals(ExchangeRate.Live(BigDecimal("1641"), "Balanz", now), repository.latest.value)
    }

    @Test
    fun `reports a failed fetch and saves nothing`() = runTest {
        repository.quotesResult = DataResult.Failure(DataError.NO_CONNECTION)

        assertEquals(DataResult.Failure(DataError.NO_CONNECTION), refresh())
        assertNull(repository.latest.value)
    }

    @Test
    fun `reports unexpected when no quote can be trusted`() = runTest {
        repository.quotesResult = DataResult.Success(listOf(dollarQuote("stale", "1641", stale = true)))

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), refresh())
        assertNull(repository.latest.value)
    }

    @Test
    fun `reports a rate that could not be saved`() = runTest {
        repository.quotesResult = DataResult.Success(listOf(dollarQuote("balanz", "1641")))
        repository.saveResult = DataResult.Failure(DataError.UNEXPECTED)

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), refresh())
    }
}
