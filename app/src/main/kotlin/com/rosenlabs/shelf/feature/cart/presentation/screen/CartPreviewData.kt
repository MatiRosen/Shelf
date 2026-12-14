@file:Suppress("MagicNumber") // Sample products, quantities and rates: data, not logic.

package com.rosenlabs.shelf.feature.cart.presentation.screen

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.core.format.PriceFormatter
import java.math.BigDecimal
import java.util.Locale

/**
 * Sample cart states for previews, UI tests and screenshots: real FakeStore products at the rate of 2026-12-13 (Balanz,
 * ARS 1641). Amounts go through [PriceFormatter], so each language shows its own format.
 */
internal object CartPreviewData {

    private val formatter = PriceFormatter()
    private val rate = BigDecimal("1641")

    private data class Sample(val id: Int, val title: String, val usd: String, val image: String)

    private val samples = listOf(
        Sample(1, "Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops", "109.95", "81fPKd-2AYL._AC_SL1500_t.png"),
        Sample(2, "Mens Casual Premium Slim Fit T-Shirts", "22.3", "71-3HjGNDUL._AC_SY879._SX._UX._SY._UY_t.png"),
        Sample(3, "Mens Cotton Jacket", "55.99", "71li-ujtlUL._AC_UX679_t.png"),
    )

    private fun ars(amount: BigDecimal, locale: Locale) = formatter.format(Money(amount, Currency.ARS), locale)

    /** A cart with [quantities] by product id; the products in [unavailable] are no longer sold. */
    private fun cart(locale: Locale, quantities: Map<Int, Int>, unavailable: Set<Int> = emptySet()): CartUiState {
        val inCart = samples.filter { it.id in quantities || it.id in unavailable }
        val lines = inCart.map { sample ->
            val image = "https://fakestoreapi.com/img/${sample.image}"
            if (sample.id in unavailable) {
                CartLineItem.Unavailable(sample.id, sample.title, image)
            } else {
                val quantity = quantities.getValue(sample.id)
                val unitPrice = BigDecimal(sample.usd) * rate
                CartLineItem.Available(
                    productId = sample.id,
                    title = sample.title,
                    imageUrl = image,
                    quantity = quantity,
                    canAddOne = quantity < 99,
                    unitPriceText = ars(unitPrice, locale),
                    subtotalText = ars(unitPrice * quantity.toBigDecimal(), locale),
                )
            }
        }
        val available = inCart.filter { it.id !in unavailable }
        val total = available.fold(BigDecimal.ZERO) { sum, sample ->
            sum + BigDecimal(sample.usd) * rate * quantities.getValue(sample.id).toBigDecimal()
        }
        return CartUiState(
            body = CartBody.Content(
                lines = lines,
                unavailableCount = unavailable.size,
                summary = CartSummary(
                    units = available.sumOf { quantities.getValue(it.id) },
                    totalText = ars(total, locale),
                    rate = CartRateLine.Live(ars(rate, locale), "Balanz"),
                ),
            ),
        )
    }

    /** Two backpacks, a T-shirt and a jacket. */
    fun content(locale: Locale): CartUiState = cart(locale, mapOf(1 to 2, 2 to 1, 3 to 1))

    /** The jacket is no longer sold: it stays, out of the total, until the user deletes it. */
    fun withUnavailable(locale: Locale): CartUiState = cart(locale, mapOf(1 to 2, 2 to 1), unavailable = setOf(3))

    fun clearDialog(locale: Locale): CartUiState = content(locale).copy(showsClearDialog = true)

    /** Right after the jacket left the cart: it is out of the lines and the total, and "Undo" offers it back. */
    fun afterDeleting(locale: Locale): CartUiState =
        cart(locale, mapOf(1 to 2, 2 to 1)).copy(message = CartMessage.Deleted(samples.last().title))

    /** 99 backpacks, the most a cart takes: their stepper cannot add more. */
    fun atMost(locale: Locale): CartUiState = cart(locale, mapOf(1 to 99, 2 to 1, 3 to 1))

    val loading = CartUiState()

    val empty = CartUiState(body = CartBody.Empty)
}
