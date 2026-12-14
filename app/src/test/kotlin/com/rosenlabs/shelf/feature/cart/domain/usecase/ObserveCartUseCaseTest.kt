package com.rosenlabs.shelf.feature.cart.domain.usecase

import app.cash.turbine.test
import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.model.CartLine
import com.rosenlabs.shelf.feature.cart.domain.repository.FakeCartRepository
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.ObserveExchangeRateUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class ObserveCartUseCaseTest {

    private val cart = FakeCartRepository()
    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository()
    private val observeCart = ObserveCartUseCase(
        cart,
        products,
        ObserveExchangeRateUseCase(rates) { ExchangeRate.Reference(BigDecimal("1650")) },
    )
    private val live = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))
    private val first = Instant.parse("2026-12-13T10:00:00Z")
    private val second = Instant.parse("2026-12-13T11:00:00Z")

    @Test
    fun `prices each line in pesos and adds up the total, in the order products were added`() = runTest {
        products.products.value = listOf(product(1, price = "109.95"), product(2, price = "10"))
        cart.items.value = listOf(CartItem(2, 3, second), CartItem(1, 2, first))
        rates.latest.value = live

        val priced = observeCart().first()

        assertEquals(listOf(1, 2), priced.lines.map { it.item.productId })
        val backpack = priced.lines[0] as CartLine.Available
        assertEquals(Money(BigDecimal("180427.95"), Currency.ARS), backpack.unitPrice)
        assertEquals(Money(BigDecimal("360855.90"), Currency.ARS), backpack.subtotal)
        assertEquals(Money(BigDecimal("410085.90"), Currency.ARS), priced.total)
        assertEquals(5, priced.units)
        assertEquals(live, priced.rate)
    }

    @Test
    fun `a discontinued product stays as an unavailable line, out of the total and the units`() = runTest {
        val discontinued = product(2, price = "20", discontinued = true)
        products.products.value = listOf(product(1, price = "10"), discontinued)
        cart.items.value = listOf(CartItem(1, 1, first), CartItem(2, 4, second))

        val priced = observeCart().first()

        assertEquals(CartLine.Unavailable(CartItem(2, 4, second), discontinued), priced.lines[1])
        assertEquals(Money(BigDecimal("16500"), Currency.ARS), priced.total)
        assertEquals(1, priced.units)
        assertEquals(1, priced.unavailableCount)
    }

    @Test
    fun `an empty cart costs nothing`() = runTest {
        val priced = observeCart().first()

        assertEquals(emptyList<CartLine>(), priced.lines)
        assertEquals(0, priced.units)
        assertEquals(0, priced.total.amount.signum())
    }

    @Test
    fun `follows the cart, the products and the rate`() = runTest {
        products.products.value = listOf(product(1, price = "10"))

        observeCart().test {
            assertEquals(emptyList<CartLine>(), awaitItem().lines)
            cart.items.value = listOf(CartItem(1, 1, first))
            assertEquals(Money(BigDecimal("16500"), Currency.ARS), awaitItem().total)
            rates.latest.value = live
            assertEquals(Money(BigDecimal("16410"), Currency.ARS), awaitItem().total)
            products.products.value = listOf(product(1, price = "10", discontinued = true))
            assertEquals(1, awaitItem().unavailableCount)
        }
    }

    @Test
    fun `follows the products again only when the set of products changes, and the rate once`() = runTest {
        products.products.value = listOf(product(1, price = "10"), product(2, price = "20"))
        cart.items.value = listOf(CartItem(1, 1, first))

        observeCart().test {
            assertEquals(1, awaitItem().units)
            cart.items.value = listOf(CartItem(1, 2, first))
            assertEquals(2, awaitItem().units)
            cart.items.value = listOf(CartItem(1, 3, first))
            assertEquals(3, awaitItem().units)
            assertEquals(1, products.productsSubscriptions)
            assertEquals(1, rates.latestSubscriptions)

            cart.items.value = listOf(CartItem(1, 3, first), CartItem(2, 1, second))
            assertEquals(listOf(1, 2), awaitItem().lines.map { it.item.productId })
            assertEquals(2, products.productsSubscriptions)

            cart.items.value = listOf(CartItem(1, 3, first))
            assertEquals(listOf(1), awaitItem().lines.map { it.item.productId })
            assertEquals(3, products.productsSubscriptions)
            assertEquals(1, rates.latestSubscriptions)
        }
    }
}
