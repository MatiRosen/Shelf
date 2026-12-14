package com.rosenlabs.shelf.feature.catalog.domain.usecase

import app.cash.turbine.test
import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.feature.catalog.domain.model.PricedProduct
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.ObserveExchangeRateUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class ObserveProductUseCaseTest {

    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository()
    private val observeProduct =
        ObserveProductUseCase(
            products,
            ObserveExchangeRateUseCase(rates) { ExchangeRate.Reference(BigDecimal("1650")) },
        )

    private val backpack = product(1, "Fjallraven Backpack", price = "109.95")

    @Test
    fun `prices the product in pesos`() = runTest {
        products.products.value = listOf(backpack)
        rates.latest.value = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))

        observeProduct(1).test {
            assertEquals(PricedProduct(backpack, Money(BigDecimal("180427.95"), Currency.ARS)), awaitItem())
        }
    }

    @Test
    fun `a product that is not cached is null`() = runTest {
        observeProduct(42).test { assertNull(awaitItem()) }
    }
}
