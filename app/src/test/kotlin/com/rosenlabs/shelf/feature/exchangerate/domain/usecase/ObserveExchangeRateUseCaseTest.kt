package com.rosenlabs.shelf.feature.exchangerate.domain.usecase

import app.cash.turbine.test
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class ObserveExchangeRateUseCaseTest {

    private val repository = FakeExchangeRateRepository()
    private val reference = ExchangeRate.Reference(BigDecimal("1650"))
    private val observe = ObserveExchangeRateUseCase(repository) { reference }

    @Test
    fun `uses the reference rate while no live rate was stored`() = runTest {
        observe().test {
            assertEquals(reference, awaitItem())
        }
    }

    @Test
    fun `a stored live rate replaces the reference rate`() = runTest {
        val live = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))

        observe().test {
            assertEquals(reference, awaitItem())
            repository.latest.value = live
            assertEquals(live, awaitItem())
        }
    }
}
