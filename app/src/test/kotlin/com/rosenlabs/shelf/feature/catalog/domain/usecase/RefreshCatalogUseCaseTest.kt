package com.rosenlabs.shelf.feature.catalog.domain.usecase

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogRefresh
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.model.BestBuyRatePolicy
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.model.dollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.RefreshExchangeRateUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class RefreshCatalogUseCaseTest {

    private val now = Instant.parse("2026-12-13T06:00:00Z")
    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository()
    private val refreshCatalog =
        RefreshCatalogUseCase(products, RefreshExchangeRateUseCase(rates, BestBuyRatePolicy(), FakeClock(now)))

    private val success = DataResult.Success(Unit)

    @Before
    fun setUp() {
        rates.quotesResult = DataResult.Success(listOf(dollarQuote("balanz", "1641")))
    }

    @Test
    fun `refreshes the products and the rate`() = runTest {
        val result = refreshCatalog()

        assertEquals(CatalogRefresh(products = success, rate = success), result)
        assertNull(result.error)
        assertEquals(1, products.refreshCount)
        assertEquals(ExchangeRate.Live(BigDecimal("1641"), "Balanz", now), rates.latest.value)
    }

    @Test
    fun `a products failure is the error to report`() = runTest {
        products.refreshResult = DataResult.Failure(DataError.NO_CONNECTION)
        rates.quotesResult = DataResult.Failure(DataError.UNEXPECTED)

        assertEquals(DataError.NO_CONNECTION, refreshCatalog().error)
    }

    @Test
    fun `a rate failure is reported when the products refresh well`() = runTest {
        rates.quotesResult = DataResult.Failure(DataError.UNEXPECTED)

        val result = refreshCatalog()

        assertEquals(success, result.products)
        assertEquals(DataError.UNEXPECTED, result.error)
    }

    @Test
    fun `both refreshes run at the same time`() = runTest {
        val gate = CompletableDeferred<Unit>()
        products.refreshGate = gate

        val refresh = async { refreshCatalog() }
        runCurrent()

        assertEquals(1, rates.fetchCount)
        assertFalse(refresh.isCompleted)
        gate.complete(Unit)
        assertEquals(CatalogRefresh(products = success, rate = success), refresh.await())
    }
}
