package com.rosenlabs.shelf.feature.cart.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.rosenlabs.shelf.ShelfDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class CartDaoTest {

    private lateinit var database: ShelfDatabase
    private lateinit var dao: CartDao
    private val first = Instant.parse("2026-12-13T10:00:00Z")
    private val second = Instant.parse("2026-12-13T11:00:00Z")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
        dao = database.cartDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `observes the items by the time they were added, then by product`() = runTest {
        dao.upsert(CartItemEntity(3, 1, second))
        dao.upsert(CartItemEntity(2, 1, first))
        dao.upsert(CartItemEntity(1, 4, first))

        dao.observeAll().test { assertEquals(listOf(1, 2, 3), awaitItem().map { it.productId }) }
    }

    @Test
    fun `an update stores what the change makes of the item and returns it as it was`() = runTest {
        assertNull(dao.update(1) { CartItemEntity(1, 1, first) })
        assertEquals(CartItemEntity(1, 1, first), dao.update(1) { it?.copy(quantity = 2) })

        assertEquals(CartItemEntity(1, 2, first), dao.find(1))
    }

    @Test
    fun `an update reads and writes in one transaction, so two quick taps never lose a unit`() = runTest {
        var changedInTransaction = false

        dao.update(1) { item ->
            changedInTransaction = database.inTransaction()
            item ?: CartItemEntity(1, 1, first)
        }

        assertTrue(changedInTransaction)
    }

    @Test
    fun `an update to null deletes the item`() = runTest {
        dao.upsert(CartItemEntity(1, 3, first))

        assertEquals(CartItemEntity(1, 3, first), dao.update(1) { null })
        assertNull(dao.find(1))
    }

    @Test
    fun `clear deletes every item`() = runTest {
        dao.upsert(CartItemEntity(1, 1, first))
        dao.upsert(CartItemEntity(2, 1, second))

        dao.clear()

        dao.observeAll().test { assertEquals(emptyList<CartItemEntity>(), awaitItem()) }
    }
}
