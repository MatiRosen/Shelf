package com.rosenlabs.shelf.feature.cart.presentation.screen

/** What the user does on the cart screen. */
sealed interface CartAction {
    data class AddOne(val productId: Int) : CartAction

    /** At one unit, takes the product out, with undo. */
    data class RemoveOne(val productId: Int) : CartAction

    data class Delete(val productId: Int) : CartAction

    data object Undo : CartAction

    data object MessageShown : CartAction

    data object ClearRequested : CartAction

    data object ClearDismissed : CartAction

    data object ClearConfirmed : CartAction

    data object Checkout : CartAction
}
