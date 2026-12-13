package com.rosenlabs.shelf.feature.catalog.domain

import app.cash.turbine.test
import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.feature.exchangerate.domain.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.ObserveExchangeRateUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class ObserveCatalogUseCaseTest {

    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository()
    private val reference = ExchangeRate.Reference(BigDecimal("1650"))
    private val observeCatalog = ObserveCatalogUseCase(products, ObserveExchangeRateUseCase(rates) { reference })

    private val balanz = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))
    private val backpack = product(1, "Fjallraven Backpack", "men's clothing", "109.95")
    private val drive = product(9, "WD Hard Drive", "electronics", "64")

    private fun ars(amount: String) = Money(BigDecimal(amount), Currency.ARS)

    @Test
    fun `prices the matching products in pesos with the stored rate`() = runTest {
        products.products.value = listOf(backpack, drive)
        rates.latest.value = balanz

        observeCatalog(CatalogQuery(category = "men's clothing")).test {
            assertEquals(
                CatalogContent(
                    products = listOf(PricedProduct(backpack, ars("180427.95"))),
                    categories = listOf("electronics", "men's clothing"),
                    rate = balanz,
                    catalogSize = 2,
                ),
                awaitItem(),
            )
        }
    }

    @Test
    fun `uses the reference rate while no live rate was stored`() = runTest {
        products.products.value = listOf(drive)

        observeCatalog(CatalogQuery()).test {
            val content = awaitItem()
            assertEquals(reference, content.rate)
            assertEquals(ars("105600"), content.products.single().price)
        }
    }

    @Test
    fun `prices follow a new rate`() = runTest {
        products.products.value = listOf(drive)

        observeCatalog(CatalogQuery()).test {
            awaitItem()
            rates.latest.value = balanz
            assertEquals(ars("105024"), awaitItem().products.single().price)
        }
    }

    @Test
    fun `an empty cache has no products and a size of zero`() = runTest {
        observeCatalog(CatalogQuery()).test {
            assertEquals(CatalogContent(emptyList(), emptyList(), reference, catalogSize = 0), awaitItem())
        }
    }
}
