package com.rosenlabs.shelf.feature.cart.presentation.screen

/** Everything the cart screen shows. Amounts come formatted for the app's language. */
data class CartUiState(
    val body: CartBody = CartBody.Loading,
    val showsClearDialog: Boolean = false,
    /** A snackbar to show once. The screen answers with `MessageShown`, or `Undo` when its action is tapped. */
    val message: CartMessage? = null,
)

sealed interface CartBody {
    data object Loading : CartBody

    data object Empty : CartBody

    data class Content(val lines: List<CartLineItem>, val unavailableCount: Int, val summary: CartSummary) : CartBody
}

/** A line of the cart screen. */
sealed interface CartLineItem {
    val productId: Int
    val title: String
    val imageUrl: String

    data class Available(
        override val productId: Int,
        override val title: String,
        override val imageUrl: String,
        val quantity: Int,
        val canAddOne: Boolean,
        val unitPriceText: String,
        val subtotalText: String,
    ) : CartLineItem

    /** No longer sold: no price, no stepper, only delete. */
    data class Unavailable(
        override val productId: Int,
        override val title: String,
        override val imageUrl: String,
    ) : CartLineItem
}

/** The units the user can buy, what they cost and the rate that priced them. */
data class CartSummary(val units: Int, val totalText: String, val rate: CartRateLine)

sealed interface CartRateLine {
    val rateText: String

    data class Live(override val rateText: String, val provider: String) : CartRateLine

    data class Reference(override val rateText: String) : CartRateLine
}

sealed interface CartMessage {
    /** A product left the cart: the snackbar offers to undo it. */
    data class Deleted(val title: String) : CartMessage

    data object ComingSoon : CartMessage

    data object WriteFailed : CartMessage
}
