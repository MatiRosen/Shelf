package com.rosenlabs.shelf.feature.cart.presentation.controls

/**
 * What the cart's controls in the catalog show: the units and the unavailable products for the top bar's button, and
 * each product's line for its card and its detail.
 */
data class CartControlsUiState(
    val units: Int = 0,
    val unavailableCount: Int = 0,
    private val products: Map<Int, ProductInCart> = emptyMap(),
) {
    fun productInCart(productId: Int): ProductInCart = products[productId] ?: ProductInCart.NONE
}

/** How many units of a product are in the cart, whether one more fits, and its title for TalkBack. */
data class ProductInCart(val quantity: Int, val canAddOne: Boolean, val title: String) {
    companion object {
        /** A product that is not in the cart. */
        val NONE = ProductInCart(quantity = 0, canAddOne = true, title = "")
    }
}
