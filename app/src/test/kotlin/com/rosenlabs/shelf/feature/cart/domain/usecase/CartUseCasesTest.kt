package com.rosenlabs.shelf.feature.cart.domain.usecase

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.repository.FakeCartRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class CartUseCasesTest {

    private val repository = FakeCartRepository()
    private val clock = FakeClock(Instant.parse("2026-12-13T12:00:00Z"))

    @Test
    fun `adding a new product puts one unit in the cart, added now`() = runTest {
        assertEquals(DataResult.Success(Unit), AddToCartUseCase(repository, clock)(7))

        assertEquals(listOf(CartItem(7, 1, clock.now)), repository.items.value)
    }

    @Test
    fun `adding a product already in the cart adds a unit and keeps its place`() = runTest {
        repository.items.value = listOf(CartItem(7, 2, Instant.parse("2026-12-13T10:00:00Z")))

        AddToCartUseCase(repository, clock)(7)

        assertEquals(listOf(CartItem(7, 3, Instant.parse("2026-12-13T10:00:00Z"))), repository.items.value)
    }

    @Test
    fun `adding stops at 99 units`() = runTest {
        repository.items.value = listOf(CartItem(7, 99, clock.now))

        AddToCartUseCase(repository, clock)(7)

        assertEquals(listOf(CartItem(7, 99, clock.now)), repository.items.value)
    }

    @Test
    fun `removing one keeps the product while units are left`() = runTest {
        repository.items.value = listOf(CartItem(7, 2, clock.now))

        assertEquals(DataResult.Success(null), RemoveOneFromCartUseCase(repository)(7))
        assertEquals(listOf(CartItem(7, 1, clock.now)), repository.items.value)
    }

    @Test
    fun `removing the last unit takes the product out and returns it`() = runTest {
        repository.items.value = listOf(CartItem(7, 1, clock.now))

        assertEquals(DataResult.Success(CartItem(7, 1, clock.now)), RemoveOneFromCartUseCase(repository)(7))
        assertEquals(emptyList<CartItem>(), repository.items.value)
    }

    @Test
    fun `removing a product that is not in the cart changes nothing`() = runTest {
        assertEquals(DataResult.Success(null), RemoveOneFromCartUseCase(repository)(7))
        assertEquals(emptyList<CartItem>(), repository.items.value)
    }

    @Test
    fun `deleting takes the product out and returns it, and restoring puts it back`() = runTest {
        val item = CartItem(7, 4, clock.now)
        repository.items.value = listOf(item)

        assertEquals(DataResult.Success(item), DeleteFromCartUseCase(repository)(7))
        assertEquals(emptyList<CartItem>(), repository.items.value)
        assertEquals(DataResult.Success(Unit), RestoreCartItemUseCase(repository)(item))
        assertEquals(listOf(item), repository.items.value)
    }

    @Test
    fun `clearing empties the cart`() = runTest {
        repository.items.value = listOf(CartItem(1, 1, clock.now), CartItem(2, 3, clock.now))

        assertEquals(DataResult.Success(Unit), ClearCartUseCase(repository)())
        assertEquals(emptyList<CartItem>(), repository.items.value)
    }

    @Test
    fun `a write that fails is reported`() = runTest {
        repository.failure = DataError.UNEXPECTED

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), AddToCartUseCase(repository, clock)(7))
        assertEquals(DataResult.Failure(DataError.UNEXPECTED), RemoveOneFromCartUseCase(repository)(7))
        assertEquals(DataResult.Failure(DataError.UNEXPECTED), DeleteFromCartUseCase(repository)(7))
        assertEquals(
            DataResult.Failure(DataError.UNEXPECTED),
            RestoreCartItemUseCase(repository)(CartItem(7, 1, clock.now)),
        )
        assertEquals(DataResult.Failure(DataError.UNEXPECTED), ClearCartUseCase(repository)())
    }
}
