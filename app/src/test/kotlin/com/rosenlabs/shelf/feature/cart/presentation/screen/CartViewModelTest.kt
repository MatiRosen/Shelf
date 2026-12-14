package com.rosenlabs.shelf.feature.cart.presentation.screen

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.core.testing.CountingDispatcher
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.core.testing.MainDispatcherRule
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.repository.FakeCartRepository
import com.rosenlabs.shelf.feature.cart.domain.usecase.AddToCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.ClearCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.DeleteFromCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.ObserveCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.RemoveOneFromCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.RestoreCartItemUseCase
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val cart = FakeCartRepository()
    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository()
    private val clock = FakeClock(Instant.parse("2026-12-13T12:00:00Z"))
    private val live = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))

    private fun viewModel(defaultDispatcher: CoroutineDispatcher = main.dispatcher) = CartViewModel(
        observeCart = ObserveCartUseCase(
            cart,
            products,
            ObserveExchangeRateUseCase(rates) { ExchangeRate.Reference(BigDecimal("1650")) },
        ),
        addToCart = AddToCartUseCase(cart, clock),
        removeOneFromCart = RemoveOneFromCartUseCase(cart),
        deleteFromCart = DeleteFromCartUseCase(cart),
        restoreCartItem = RestoreCartItemUseCase(cart),
        clearCart = ClearCartUseCase(cart),
        priceFormatter = PriceFormatter(),
        defaultDispatcher = defaultDispatcher,
    ).also { it.onLocaleChanged(Locale.US) }

    /** A ViewModel whose state is collected, as the screen does. */
    private fun TestScope.collected(): CartViewModel = viewModel().also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private val CartViewModel.content: CartBody.Content get() = uiState.value.body as CartBody.Content

    @Test
    fun `an empty cart is empty`() = runTest {
        assertEquals(CartBody.Empty, collected().uiState.value.body)
    }

    @Test
    fun `shows each line, the total and the rate, formatted`() = runTest {
        products.products.value = listOf(product(1, "Backpack", price = "109.95"))
        cart.items.value = listOf(CartItem(1, 2, clock.now))
        rates.latest.value = live

        val content = collected().content

        assertEquals(
            listOf(
                CartLineItem.Available(
                    productId = 1,
                    title = "Backpack",
                    imageUrl = "https://fakestoreapi.com/img/1.png",
                    quantity = 2,
                    canAddOne = true,
                    unitPriceText = "ARS\u00A0180,427.95",
                    subtotalText = "ARS\u00A0360,855.90",
                ),
            ),
            content.lines,
        )
        assertEquals(
            CartSummary(2, "ARS\u00A0360,855.90", CartRateLine.Live("ARS\u00A01,641.00", "Balanz")),
            content.summary,
        )
    }

    @Test
    fun `without a live rate the summary names the reference rate`() = runTest {
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 1, clock.now))

        assertEquals(CartRateLine.Reference("ARS\u00A01,650.00"), collected().content.summary.rate)
    }

    @Test
    fun `an unavailable line is counted and left out of the total`() = runTest {
        products.products.value = listOf(product(1, price = "10"), product(2, "Cap", discontinued = true))
        cart.items.value = listOf(CartItem(1, 1, clock.now), CartItem(2, 3, clock.now))

        val content = collected().content

        assertEquals(CartLineItem.Unavailable(2, "Cap", "https://fakestoreapi.com/img/2.png"), content.lines[1])
        assertEquals(1, content.unavailableCount)
        assertEquals("ARS\u00A016,500.00", content.summary.totalText)
    }

    @Test
    fun `the last unit out offers to undo, and undo puts the line back where it was`() = runTest {
        products.products.value = listOf(product(1, "Backpack"), product(2))
        val item = CartItem(1, 1, Instant.parse("2026-12-13T10:00:00Z"))
        cart.items.value = listOf(item, CartItem(2, 1, clock.now))
        val viewModel = collected()

        viewModel.onAction(CartAction.RemoveOne(1))
        assertEquals(CartMessage.Deleted("Backpack"), viewModel.uiState.value.message)
        assertEquals(listOf(2), viewModel.content.lines.map { it.productId })

        viewModel.onAction(CartAction.Undo)
        assertEquals(listOf(1, 2), viewModel.content.lines.map { it.productId })
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `taking out a unit while more are left offers nothing`() = runTest {
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 3, clock.now))
        val viewModel = collected()

        viewModel.onAction(CartAction.RemoveOne(1))
        viewModel.onAction(CartAction.AddOne(1))
        viewModel.onAction(CartAction.AddOne(1))

        assertNull(viewModel.uiState.value.message)
        assertEquals(4, (viewModel.content.lines.single() as CartLineItem.Available).quantity)
    }

    @Test
    fun `a deleted line can be put back with its units, where it was`() = runTest {
        products.products.value = listOf(product(1, "Backpack"), product(2))
        cart.items.value = listOf(CartItem(1, 5, Instant.parse("2026-12-13T10:00:00Z")), CartItem(2, 1, clock.now))
        val viewModel = collected()

        viewModel.onAction(CartAction.Delete(1))
        assertEquals(CartMessage.Deleted("Backpack"), viewModel.uiState.value.message)
        assertEquals(listOf(2), viewModel.content.lines.map { it.productId })

        viewModel.onAction(CartAction.Undo)
        assertEquals(listOf(1, 2), viewModel.content.lines.map { it.productId })
        assertEquals(5, (viewModel.content.lines.first() as CartLineItem.Available).quantity)
    }

    @Test
    fun `a delete can no longer be undone once its message is gone`() = runTest {
        products.products.value = listOf(product(1, "Backpack"))
        cart.items.value = listOf(CartItem(1, 5, clock.now))
        val viewModel = collected()

        viewModel.onAction(CartAction.Delete(1))
        viewModel.onAction(CartAction.MessageShown)
        viewModel.onAction(CartAction.Undo)

        assertEquals(CartBody.Empty, viewModel.uiState.value.body)
    }

    @Test
    fun `clearing asks first, and only a confirmation clears`() = runTest {
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 1, clock.now))
        val viewModel = collected()

        viewModel.onAction(CartAction.ClearRequested)
        assertTrue(viewModel.uiState.value.showsClearDialog)
        viewModel.onAction(CartAction.ClearDismissed)
        assertFalse(viewModel.uiState.value.showsClearDialog)
        assertEquals(1, viewModel.content.lines.size)

        viewModel.onAction(CartAction.ClearRequested)
        viewModel.onAction(CartAction.ClearConfirmed)
        assertFalse(viewModel.uiState.value.showsClearDialog)
        assertEquals(CartBody.Empty, viewModel.uiState.value.body)
    }

    @Test
    fun `buying says it arrives in the next version`() = runTest {
        val viewModel = collected()

        viewModel.onAction(CartAction.Checkout)

        assertEquals(CartMessage.ComingSoon, viewModel.uiState.value.message)
    }

    @Test
    fun `a write that fails says the cart could not be updated`() = runTest {
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 1, clock.now))
        val viewModel = collected()
        cart.failure = DataError.UNEXPECTED

        viewModel.onAction(CartAction.AddOne(1))

        assertEquals(CartMessage.WriteFailed, viewModel.uiState.value.message)
    }

    @Test
    fun `a removal that fails says the cart could not be updated, and keeps the line`() = runTest {
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 1, clock.now))
        val viewModel = collected()
        cart.failure = DataError.UNEXPECTED

        viewModel.onAction(CartAction.RemoveOne(1))

        assertEquals(CartMessage.WriteFailed, viewModel.uiState.value.message)
        assertEquals(listOf(1), viewModel.content.lines.map { it.productId })
    }

    @Test
    fun `maps the cart on the default dispatcher, off the main thread`() = runTest {
        val cpu = CountingDispatcher()
        products.products.value = listOf(product(1))
        cart.items.value = listOf(CartItem(1, 1, clock.now))
        val viewModel = viewModel(defaultDispatcher = cpu)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(1, viewModel.content.lines.size)
        assertTrue(cpu.dispatches > 0)
    }

    @Test
    fun `prices follow the app's language`() = runTest {
        products.products.value = listOf(product(1, price = "10"))
        cart.items.value = listOf(CartItem(1, 1, clock.now))
        val viewModel = collected()

        viewModel.onLocaleChanged(Locale.forLanguageTag("es-AR"))

        assertEquals("$\u00A016.500,00", viewModel.content.summary.totalText)
    }
}
