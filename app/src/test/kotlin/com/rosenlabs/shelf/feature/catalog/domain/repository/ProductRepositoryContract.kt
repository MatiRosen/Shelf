package com.rosenlabs.shelf.feature.catalog.domain.repository

import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * What every [ProductRepository] does with a query. It runs against the fake the ViewModel tests use and against
 * Room, so the fake behaves like the app.
 */
abstract class ProductRepositoryContract {

    /** A repository whose cache holds [products], the discontinued ones marked as such. */
    protected abstract suspend fun repositoryWith(vararg products: Product): ProductRepository

    private suspend fun ProductRepository.ids(
        query: CatalogQuery = CatalogQuery(),
        offset: Int = 0,
        limit: Int = 100,
    ): List<Int> = find(query, offset, limit).map { it.id }

    @Test
    fun `with no search or category every product shows, A to Z`() = runTest {
        assertEquals(listOf(2, 1), repositoryWith(product(1, "Shirt"), product(2, "Bag")).ids())
    }

    @Test
    fun `search matches part of the title, ignoring case, accents and surrounding spaces`() = runTest {
        val repository = repositoryWith(product(1, "Café Backpack"), product(2, "Shirt"))

        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "  PACK ")))
        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "cafe")))
        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "CAFÉ")))
    }

    @Test
    fun `search ignores the description`() = runTest {
        val repository = repositoryWith(product(1, "Shirt", description = "Fits in a backpack"))

        assertEquals(emptyList<Int>(), repository.ids(CatalogQuery(search = "backpack")))
    }

    @Test
    fun `search takes LIKE's wildcards literally`() = runTest {
        val repository = repositoryWith(
            product(1, "50% off"),
            product(2, "500 off"),
            product(3, "a_b"),
            product(4, "axb"),
            product(5, "back\\slash"),
        )

        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "50%")))
        assertEquals(listOf(3), repository.ids(CatalogQuery(search = "a_b")))
        assertEquals(listOf(5), repository.ids(CatalogQuery(search = "k\\s")))
    }

    @Test
    fun `the category filter keeps that category only`() = runTest {
        val repository = repositoryWith(product(1, "Bag", "jewelery"), product(2, "Cap"), product(3, "Axe", "jewelery"))

        assertEquals(listOf(3, 1), repository.ids(CatalogQuery(category = "jewelery")))
    }

    @Test
    fun `search and category combine`() = runTest {
        val repository = repositoryWith(
            product(1, "Gold Ring", "jewelery"),
            product(2, "Ring Light", "electronics"),
            product(3, "Necklace", "jewelery"),
        )

        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "ring", category = "jewelery")))
    }

    @Test
    fun `every order keeps ties in id order`() = runTest {
        val repository = repositoryWith(
            product(3, "Bag", price = "10"),
            product(1, "bag", price = "10.00"),
            product(2, "Axe", price = "5.5"),
        )

        assertEquals(listOf(2, 1, 3), repository.ids(CatalogQuery(sort = ProductSort.TITLE_ASCENDING)))
        assertEquals(listOf(1, 3, 2), repository.ids(CatalogQuery(sort = ProductSort.TITLE_DESCENDING)))
        assertEquals(listOf(2, 1, 3), repository.ids(CatalogQuery(sort = ProductSort.PRICE_ASCENDING)))
        assertEquals(listOf(1, 3, 2), repository.ids(CatalogQuery(sort = ProductSort.PRICE_DESCENDING)))
    }

    @Test
    fun `reads a page after skipping the first products`() = runTest {
        val repository = repositoryWith(*(1..5).map { product(it) }.toTypedArray())

        assertEquals(listOf(2, 3), repository.ids(offset = 1, limit = 2))
        assertEquals(emptyList<Int>(), repository.ids(offset = 5, limit = 2))
    }

    @Test
    fun `the overview lists each category once, sorted, and counts the cache and the matches`() = runTest {
        val repository =
            repositoryWith(product(1, category = "jewelery"), product(2), product(3, category = "jewelery"))

        assertEquals(
            CatalogOverview(listOf("electronics", "jewelery"), catalogSize = 3, matchCount = 2),
            repository.overview(CatalogQuery(category = "jewelery")),
        )
    }

    @Test
    fun `an empty cache has no categories and counts zero`() = runTest {
        assertEquals(CatalogOverview(emptyList(), 0, 0), repositoryWith().overview(CatalogQuery()))
    }

    @Test
    fun `discontinued products are not found, counted or listed by category`() = runTest {
        val repository = repositoryWith(product(1, "Bag"), product(2, "Cap", "jewelery", discontinued = true))

        assertEquals(listOf(1), repository.ids())
        assertEquals(CatalogOverview(listOf("electronics"), 1, 1), repository.overview(CatalogQuery()))
    }

    @Test
    fun `a discontinued product has no detail`() = runTest {
        val repository = repositoryWith(product(1, discontinued = true))

        assertNull(repository.observeProduct(1).first())
    }

    @Test
    fun `products by id include the discontinued ones, marked`() = runTest {
        val repository = repositoryWith(product(1), product(2, discontinued = true), product(3))

        assertEquals(
            listOf(1 to false, 2 to true),
            repository.observeProducts(setOf(1, 2, 42)).first().sortedBy { it.id }.map { it.id to it.isDiscontinued },
        )
    }
}
