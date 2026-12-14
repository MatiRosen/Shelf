package com.rosenlabs.shelf.feature.cart.presentation.screen

import com.rosenlabs.shelf.feature.cart.presentation.controls.CartControlsTestTags

/** Test tags of the cart screen (CLAUDE.md rule 10). The steppers use [CartControlsTestTags]. */
object CartTestTags {
    const val SCREEN = "cart_screen"
    const val BACK_BUTTON = "cart_back_button"
    const val CLEAR_BUTTON = "cart_clear_button"
    const val CLEAR_DIALOG = "cart_clear_dialog"
    const val CLEAR_CONFIRM = "cart_clear_confirm"
    const val CLEAR_CANCEL = "cart_clear_cancel"
    const val LOADING = "cart_loading"
    const val EMPTY = "cart_empty"
    const val BROWSE_BUTTON = "cart_browse_button"
    const val LINES = "cart_lines"
    const val UNAVAILABLE_NOTICE = "cart_unavailable_notice"
    const val SUMMARY = "cart_summary"
    const val UNITS = "cart_units"
    const val TOTAL = "cart_total"
    const val RATE = "cart_rate"
    const val CHECKOUT_BUTTON = "cart_checkout_button"
    const val SNACKBAR = "cart_snackbar"

    fun line(productId: Int) = "cart_line_$productId"

    fun unitPrice(productId: Int) = "cart_unit_price_$productId"

    fun subtotal(productId: Int) = "cart_subtotal_$productId"

    fun unavailable(productId: Int) = "cart_unavailable_$productId"

    fun deleteButton(productId: Int) = "cart_delete_$productId"
}
