package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.ShelfDatabase
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductSearchDaoTest {

    private lateinit var database: ShelfDatabase
    private lateinit var cache: ProductDao
    private lateinit var dao: ProductSearchDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
        cache = database.productDao()
        dao = database.productSearchDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun idsByTitle(category: String? = null, pattern: String = "%", offset: Int = 0, limit: Int = 10) =
        dao.byTitleAscending(category, pattern, offset, limit).map { it.id }

    @Test
    fun `title orders sort by search key, ties in id order`() = runTest {
        cache.storeRefresh(listOf(productEntity(3, "b"), productEntity(1, "B"), productEntity(2, "a")))

        assertEquals(listOf(2, 1, 3), idsByTitle())
        assertEquals(listOf(1, 3, 2), dao.byTitleDescending(null, "%", 0, 10).map { it.id })
    }

    @Test
    fun `price orders sort by cents, ties in id order`() = runTest {
        cache.storeRefresh(
            listOf(productEntity(3, price = "10"), productEntity(1, price = "10.00"), productEntity(2, price = "5.5")),
        )

        assertEquals(listOf(2, 1, 3), dao.byPriceAscending(null, "%", 0, 10).map { it.id })
        assertEquals(listOf(1, 3, 2), dao.byPriceDescending(null, "%", 0, 10).map { it.id })
    }

    @Test
    fun `filters by category and by a pattern on the search key`() = runTest {
        cache.storeRefresh(
            listOf(
                productEntity(1, "Gold Ring", category = "jewelery"),
                productEntity(2, "Ring Light"),
                productEntity(3, "Necklace", category = "jewelery"),
            ),
        )

        assertEquals(listOf(1), idsByTitle(category = "jewelery", pattern = "%ring%"))
        assertEquals(listOf(1, 2), idsByTitle(pattern = "%ring%"))
    }

    @Test
    fun `a backslash escapes the pattern's wildcards`() = runTest {
        cache.storeRefresh(listOf(productEntity(1, "50% off"), productEntity(2, "500 off")))

        assertEquals(listOf(1), idsByTitle(pattern = "%50\\%%"))
    }

    @Test
    fun `reads a page from an offset`() = runTest {
        cache.storeRefresh((1..5).map { productEntity(it) })

        assertEquals(listOf(2, 3), idsByTitle(offset = 1, limit = 2))
    }

    @Test
    fun `the overview counts every product and the matches, and lists each category once, sorted`() = runTest {
        cache.storeRefresh(
            listOf(
                productEntity(1, category = "jewelery"),
                productEntity(2, category = "electronics"),
                productEntity(3, category = "jewelery"),
            ),
        )

        assertEquals(
            CatalogOverview(categories = listOf("electronics", "jewelery"), catalogSize = 3, matchCount = 2),
            dao.overview(category = "jewelery", pattern = "%"),
        )
    }

    @Test
    fun `discontinued products are left out of every order, the counts and the categories`() = runTest {
        cache.storeRefresh(listOf(productEntity(1, "a"), productEntity(2, "b", category = "jewelery")))
        cache.storeRefresh(listOf(productEntity(1, "a")))

        assertEquals(listOf(1), idsByTitle())
        assertEquals(listOf(1), dao.byTitleDescending(null, "%", 0, 10).map { it.id })
        assertEquals(listOf(1), dao.byPriceAscending(null, "%", 0, 10).map { it.id })
        assertEquals(listOf(1), dao.byPriceDescending(null, "%", 0, 10).map { it.id })
        assertEquals(CatalogOverview(listOf("electronics"), 1, 1), dao.overview(null, "%"))
    }
}
