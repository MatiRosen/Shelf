package com.rosenlabs.shelf.feature.cart.presentation.controls

import com.rosenlabs.shelf.core.testing.CountingDispatcher
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.core.testing.MainDispatcherRule
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.repository.FakeCartRepository
import com.rosenlabs.shelf.feature.cart.domain.usecase.AddToCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.ObserveCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.RemoveOneFromCartUseCase
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.ObserveExchangeRateUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CartControlsViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val cart = FakeCartRepository()
    private val products = FakeProductRepository()
    private val clock = FakeClock(Instant.parse("2026-12-13T12:00:00Z"))

    /** A ViewModel whose state is collected from the start, as the catalog's controls do. */
    private fun TestScope.collected(defaultDispatcher: CoroutineDispatcher = main.dispatcher) = CartControlsViewModel(
        observeCart = ObserveCartUseCase(
            cart,
            products,
            ObserveExchangeRateUseCase(FakeExchangeRateRepository()) { ExchangeRate.Reference(BigDecimal("1650")) },
        ),
        addToCart = AddToCartUseCase(cart, clock),
        removeOneFromCart = RemoveOneFromCartUseCase(cart),
        defaultDispatcher = defaultDispatcher,
    ).also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `counts the units on sale and the unavailable products`() = runTest {
        products.products.value = listOf(product(1), product(2), product(3, discontinued = true))
        cart.items.value = listOf(CartItem(1, 2, clock.now), CartItem(2, 1, clock.now), CartItem(3, 5, clock.now))

        val state = collected().uiState.value

        assertEquals(3, state.units)
        assertEquals(1, state.unavailableCount)
        assertEquals(ProductInCart(2, canAddOne = true, title = "Product 1"), state.productInCart(1))
        assertEquals(ProductInCart.NONE, state.productInCart(42))
    }

    @Test
    fun `maps the cart on the default dispatcher, off the main thread`() = runTest {
        val cpu = CountingDispatcher()
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 2, clock.now))

        val state = collected(defaultDispatcher = cpu).uiState.value

        assertEquals(2, state.units)
        assertTrue(cpu.dispatches > 0)
    }

    @Test
    fun `adds and removes one unit`() = runTest {
        products.products.value = listOf(product(1))
        val viewModel = collected()

        viewModel.addOne(1)
        viewModel.addOne(1)
        viewModel.removeOne(1)

        assertEquals(1, viewModel.uiState.value.productInCart(1).quantity)
        assertEquals(1, viewModel.uiState.value.units)
    }

    @Test
    fun `removing the last unit takes the product out`() = runTest {
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 1, clock.now))
        val viewModel = collected()

        viewModel.removeOne(1)

        assertEquals(ProductInCart.NONE, viewModel.uiState.value.productInCart(1))
    }

    @Test
    fun `stops adding at 99`() = runTest {
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 99, clock.now))

        assertFalse(collected().uiState.value.productInCart(1).canAddOne)
    }
}
