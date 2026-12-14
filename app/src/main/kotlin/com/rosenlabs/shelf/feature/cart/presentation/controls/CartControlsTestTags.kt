package com.rosenlabs.shelf.feature.cart.presentation.controls

/** Test tags of the cart's controls, wherever the app shows them (CLAUDE.md rule 10). */
object CartControlsTestTags {
    const val CART_BUTTON = "cart_controls_cart_button"
    const val CART_BADGE = "cart_controls_cart_badge"
    const val CART_WARNING = "cart_controls_cart_warning"

    /** The product card's "Add" button. */
    fun addButton(productId: Int) = "cart_controls_add_$productId"

    fun detailAddButton(productId: Int) = "cart_controls_detail_add_$productId"

    /** The stepper of the product detail and of the cart's lines. */
    fun addOne(productId: Int) = "cart_controls_add_one_$productId"

    fun removeOne(productId: Int) = "cart_controls_remove_one_$productId"

    fun quantity(productId: Int) = "cart_controls_quantity_$productId"

    /** The product card's stepper. Its own tags: a tablet shows a product's card and its detail at once. */
    fun cardAddOne(productId: Int) = "cart_controls_card_add_one_$productId"

    fun cardRemoveOne(productId: Int) = "cart_controls_card_remove_one_$productId"

    fun cardQuantity(productId: Int) = "cart_controls_card_quantity_$productId"

    /** The tags of one stepper's buttons and count. */
    data class StepperTags(val removeOne: String, val quantity: String, val addOne: String)

    fun stepper(productId: Int) = StepperTags(removeOne(productId), quantity(productId), addOne(productId))

    fun cardStepper(productId: Int) =
        StepperTags(cardRemoveOne(productId), cardQuantity(productId), cardAddOne(productId))
}
