package com.rosenlabs.shelf.feature.cart.domain.model

import kotlin.time.Instant

/**
 * A product in the cart: how many units, and when it was first added, which sets its place. The cart keeps no copy of
 * the product: its title, photo and price are read from the catalog, so the cart always shows today's price.
 */
data class CartItem(val productId: Int, val quantity: Int, val addedAt: Instant) {

    init {
        require(quantity in 1..MAX_QUANTITY) { "A cart item has 1 to $MAX_QUANTITY units, not $quantity" }
    }

    /** Whether one more unit fits. */
    val canAddOne: Boolean get() = quantity < MAX_QUANTITY

    /** One more unit, or the same item at [MAX_QUANTITY]. */
    fun plusOne(): CartItem = if (canAddOne) copy(quantity = quantity + 1) else this

    /** One unit less, or null when this was the last one: the product leaves the cart. */
    fun minusOne(): CartItem? = if (quantity > 1) copy(quantity = quantity - 1) else null

    companion object {
        /** The most units of one product a cart takes. */
        const val MAX_QUANTITY = 99
    }
}
