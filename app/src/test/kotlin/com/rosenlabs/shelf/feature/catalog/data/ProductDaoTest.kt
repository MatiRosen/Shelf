package com.rosenlabs.shelf.feature.catalog.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.rosenlabs.shelf.ShelfDatabase
import com.rosenlabs.shelf.feature.catalog.domain.toSearchKey
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class ProductDaoTest {

    private lateinit var database: ShelfDatabase
    private lateinit var dao: ProductDao

    private fun entity(
        id: Int,
        title: String = "Product $id",
        price: String = "109.95",
        category: String = "electronics",
    ) = ProductEntity(
        id = id,
        title = title,
        description = "Description",
        category = category,
        priceUsd = BigDecimal(price),
        priceUsdCents = BigDecimal(price).toCents(),
        searchTitle = title.toSearchKey(),
        imageUrl = "https://fakestoreapi.com/img/$id.png",
        ratingRate = 3.9,
        ratingCount = 120,
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
        dao = database.productDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `observes every product in id order`() = runTest {
        dao.replaceAll(listOf(entity(2), entity(1)))

        dao.observeAll().test { assertEquals(listOf(entity(1), entity(2)), awaitItem()) }
    }

    @Test
    fun `replacing removes the products the API no longer returns`() = runTest {
        dao.replaceAll(listOf(entity(1), entity(2)))
        dao.replaceAll(listOf(entity(2, title = "Renamed")))

        dao.observeAll().test { assertEquals(listOf(entity(2, title = "Renamed")), awaitItem()) }
    }

    @Test
    fun `observes one product by id, or null`() = runTest {
        dao.replaceAll(listOf(entity(1)))

        dao.observe(1).test { assertEquals(entity(1), awaitItem()) }
        dao.observe(42).test { assertNull(awaitItem()) }
    }

    @Test
    fun `prices keep every decimal`() = runTest {
        dao.replaceAll(listOf(entity(1, price = "1782.0860301507535")))

        dao.observe(1).test { assertEquals(BigDecimal("1782.0860301507535"), awaitItem()?.priceUsd) }
    }
}
