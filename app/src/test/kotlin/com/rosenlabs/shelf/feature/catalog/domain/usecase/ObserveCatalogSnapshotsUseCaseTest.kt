package com.rosenlabs.shelf.feature.catalog.domain.usecase

import app.cash.turbine.test
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogSnapshot
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.ObserveExchangeRateUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class ObserveCatalogSnapshotsUseCaseTest {

    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository()
    private val reference = ExchangeRate.Reference(BigDecimal("1650"))
    private val balanz = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))
    private val observe = ObserveCatalogSnapshotsUseCase(products, ObserveExchangeRateUseCase(rates) { reference })

    @Test
    fun `the first snapshot has the query's overview, the rate in use and revision 0`() = runTest {
        products.products.value = listOf(product(1, category = "jewelery"), product(2))
        val jewelery = CatalogQuery(category = "jewelery")

        observe(jewelery).test {
            assertEquals(
                CatalogSnapshot(jewelery, CatalogOverview(listOf("electronics", "jewelery"), 2, 1), reference, 0),
                awaitItem(),
            )
        }
    }

    @Test
    fun `a change to the products is a new snapshot with the next revision`() = runTest {
        observe(CatalogQuery()).test {
            assertEquals(0, awaitItem().overview.catalogSize)
            products.products.value = listOf(product(1))

            val next = awaitItem()
            assertEquals(1, next.revision)
            assertEquals(1, next.overview.catalogSize)
        }
    }

    @Test
    fun `a new rate is a new snapshot`() = runTest {
        observe(CatalogQuery()).test {
            assertEquals(reference, awaitItem().rate)
            rates.latest.value = balanz

            assertEquals(balanz, awaitItem().rate)
        }
    }
}
