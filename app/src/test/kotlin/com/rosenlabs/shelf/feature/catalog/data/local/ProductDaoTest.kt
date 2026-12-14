package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.rosenlabs.shelf.ShelfDatabase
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
    fun `a refresh marks the products the API no longer returns as discontinued`() = runTest {
        dao.storeRefresh(listOf(productEntity(1), productEntity(2)))
        dao.storeRefresh(listOf(productEntity(2, title = "Renamed")))

        dao.observe(1).test { assertNull(awaitItem()) }
        dao.observeByIds(listOf(1, 2)).test {
            assertEquals(
                listOf(productEntity(1, discontinued = true), productEntity(2, title = "Renamed")),
                awaitItem().sortedBy { it.id },
            )
        }
    }

    @Test
    fun `a product the API returns again is back on sale`() = runTest {
        dao.storeRefresh(listOf(productEntity(1)))
        dao.storeRefresh(emptyList())
        dao.storeRefresh(listOf(productEntity(1)))

        dao.observe(1).test { assertEquals(productEntity(1), awaitItem()) }
    }

    @Test
    fun `observes one product by id, or null`() = runTest {
        dao.storeRefresh(listOf(productEntity(1)))

        dao.observe(1).test { assertEquals(productEntity(1), awaitItem()) }
        dao.observe(42).test { assertNull(awaitItem()) }
    }

    @Test
    fun `prices keep every decimal`() = runTest {
        dao.storeRefresh(listOf(productEntity(1, price = "1782.0860301507535")))

        dao.observe(1).test { assertEquals(BigDecimal("1782.0860301507535"), awaitItem()?.priceUsd) }
    }
}
