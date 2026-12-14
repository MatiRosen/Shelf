package com.rosenlabs.shelf.feature.catalog.domain.usecase

import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogSnapshot
import com.rosenlabs.shelf.feature.catalog.domain.model.PricedProduct
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.model.toArs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class GetCatalogPageUseCaseTest {

    private val products = FakeProductRepository()

    @Test
    fun `reads a page of the snapshot's products, priced in pesos with its rate`() = runTest {
        val bag = product(2, "Bag", price = "2.5")
        products.products.value = listOf(product(1, "Axe"), bag, product(3, "Cap"))
        val snapshot = CatalogSnapshot(
            query = CatalogQuery(),
            overview = CatalogOverview(listOf("electronics"), 3, 3),
            rate = ExchangeRate.Reference(BigDecimal("1650")),
            revision = 0,
        )

        assertEquals(
            listOf(PricedProduct(bag, snapshot.rate.toArs(bag.price))),
            GetCatalogPageUseCase(products)(snapshot, offset = 1, limit = 1),
        )
    }
}
