package com.rosenlabs.shelf.feature.catalog.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.rosenlabs.shelf.ShelfDatabase
import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.core.testing.CountingDispatcher
import com.rosenlabs.shelf.feature.catalog.data.remote.InMemoryFakeStoreApi
import com.rosenlabs.shelf.feature.catalog.data.remote.ProductDto
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class OfflineFirstProductRepositoryTest {

    private val api = InMemoryFakeStoreApi()
    private val cpu = CountingDispatcher()
    private val io = CountingDispatcher()
    private lateinit var database: ShelfDatabase
    private lateinit var repository: OfflineFirstProductRepository

    private fun dto(id: Int) = ProductDto(
        id = id,
        title = "Product $id",
        price = 109.95,
        category = "electronics",
        image = "https://fakestoreapi.com/img/$id.png",
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
        repository = OfflineFirstProductRepository(api, database, cpu, io)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `refreshing stores the API's products`() = runTest {
        api.products = listOf(dto(1), dto(2))

        assertEquals(DataResult.Success(Unit), repository.refresh())
        assertEquals(listOf(1, 2), repository.find(CatalogQuery(), offset = 0, limit = 10).map { it.id })
    }

    @Test
    fun `a failed refresh keeps the cached products`() = runTest {
        api.products = listOf(dto(1))
        repository.refresh()
        api.failure = IOException("offline")

        assertEquals(DataResult.Failure(DataError.NO_CONNECTION), repository.refresh())
        assertEquals(listOf(1), repository.find(CatalogQuery(), offset = 0, limit = 10).map { it.id })
    }

    @Test
    fun `a refresh the cache cannot store is an unexpected error and keeps the cached products`() = runTest {
        api.products = listOf(dto(1))
        repository.refresh()
        // The trigger makes SQLite refuse product 2, as a full disk would refuse the write.
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER refuse_product_2 BEFORE INSERT ON products WHEN NEW.id = 2 " +
                "BEGIN SELECT RAISE(ABORT, 'disk full'); END",
        )
        api.products = listOf(dto(2))

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), repository.refresh())
        assertEquals(listOf(1), repository.find(CatalogQuery(), offset = 0, limit = 10).map { it.id })
    }

    @Test
    fun `the refresh maps the answer on the CPU dispatcher, not on the caller's thread`() = runTest {
        api.products = (1..3).map { dto(it) }

        repository.refresh()

        assertTrue(cpu.dispatches > 0)
    }

    @Test
    fun `the refresh calls the API on the IO dispatcher, not on the caller's thread`() = runTest {
        api.products = listOf(dto(1))

        repository.refresh()

        assertTrue(io.dispatches > 0)
    }

    @Test
    fun `tells about a change after every refresh`() = runTest {
        repository.observeChanges().test {
            awaitItem()
            api.products = listOf(dto(1))
            repository.refresh()
            awaitItem()
        }
    }

    @Test
    fun `observes one product priced in dollars`() = runTest {
        api.products = listOf(dto(1))
        repository.refresh()

        repository.observeProduct(1).test {
            assertEquals(Money(BigDecimal("109.95"), Currency.USD), awaitItem()?.price)
        }
    }
}
