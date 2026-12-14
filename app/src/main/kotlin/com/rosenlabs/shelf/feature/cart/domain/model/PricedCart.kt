package com.rosenlabs.shelf.feature.cart.domain.model

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import java.math.BigDecimal

/** The cart as the user sees it: each item with its product, priced in pesos with [rate]. */
data class PricedCart(val lines: List<CartLine>, val rate: ExchangeRate) {

    private val available: List<CartLine.Available> = lines.filterIsInstance<CartLine.Available>()

    /** The units the user can buy: unavailable products do not count. */
    val units: Int = available.sumOf { it.item.quantity }

    /** What the available lines cost, exact: rounding happens only when it is displayed. */
    val total: Money = Money(available.fold(BigDecimal.ZERO) { sum, line -> sum + line.subtotal.amount }, Currency.ARS)

    /** The products the cart holds that FakeStore no longer sells. */
    val unavailableCount: Int = lines.count { it is CartLine.Unavailable }
}

/** One product in the cart. */
sealed interface CartLine {
    val item: CartItem
    val product: Product

    /** On sale: [unitPrice] is in pesos, with the cart's rate. */
    data class Available(override val item: CartItem, override val product: Product, val unitPrice: Money) : CartLine {
        val subtotal: Money = Money(unitPrice.amount.multiply(item.quantity.toBigDecimal()), unitPrice.currency)
    }

    /** FakeStore no longer sells it: it stays, out of the total, until the user deletes it. */
    data class Unavailable(override val item: CartItem, override val product: Product) : CartLine
}
