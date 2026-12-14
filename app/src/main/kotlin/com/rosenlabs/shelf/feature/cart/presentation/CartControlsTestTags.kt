package com.rosenlabs.shelf.feature.cart.presentation

/** Test tags of the cart's controls, wherever the app shows them (CLAUDE.md rule 10). */
object CartControlsTestTags {
    const val CART_BUTTON = "cart_controls_cart_button"
    const val CART_BADGE = "cart_controls_cart_badge"
    const val CART_WARNING = "cart_controls_cart_warning"

    fun addButton(productId: Int) = "cart_controls_add_$productId"

    fun detailAddButton(productId: Int) = "cart_controls_detail_add_$productId"

    fun addOne(productId: Int) = "cart_controls_add_one_$productId"

    fun removeOne(productId: Int) = "cart_controls_remove_one_$productId"

    fun quantity(productId: Int) = "cart_controls_quantity_$productId"
}
