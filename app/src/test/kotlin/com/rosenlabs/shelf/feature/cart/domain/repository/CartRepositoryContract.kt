package com.rosenlabs.shelf.feature.cart.domain.repository

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

/**
 * What every [CartRepository] does. It runs against the fake the domain and ViewModel tests use and against Room, so
 * the fake behaves like the app.
 */
abstract class CartRepositoryContract {

    protected abstract fun repository(): CartRepository

    private val first = Instant.parse("2026-12-13T10:00:00Z")
    private val second = Instant.parse("2026-12-13T11:00:00Z")

    @Test
    fun `items come in the order they were added`() = runTest {
        val repository = repository()
        repository.update(2) { CartItem(2, 1, second) }
        repository.update(1) { CartItem(1, 5, first) }

        assertEquals(listOf(CartItem(1, 5, first), CartItem(2, 1, second)), repository.observeItems().first())
    }

    @Test
    fun `items added at the same time come in product order`() = runTest {
        val repository = repository()
        repository.update(2) { CartItem(2, 1, first) }
        repository.update(1) { CartItem(1, 1, first) }

        assertEquals(listOf(1, 2), repository.observeItems().first().map { it.productId })
    }

    @Test
    fun `an update returns the item as it was, and null takes it out`() = runTest {
        val repository = repository()

        assertEquals(DataResult.Success(null), repository.update(1) { CartItem(1, 1, first) })
        assertEquals(DataResult.Success(CartItem(1, 1, first)), repository.update(1) { it?.plusOne() })
        assertEquals(DataResult.Success(CartItem(1, 2, first)), repository.update(1) { null })
        assertEquals(emptyList<CartItem>(), repository.observeItems().first())
    }

    @Test
    fun `clear takes every item out`() = runTest {
        val repository = repository()
        repository.update(1) { CartItem(1, 1, first) }
        repository.update(2) { CartItem(2, 3, second) }

        assertEquals(DataResult.Success(Unit), repository.clear())
        assertEquals(emptyList<CartItem>(), repository.observeItems().first())
    }
}
