package com.rosenlabs.shelf.feature.cart.presentation

import java.util.Locale

/** The cart's states the screenshot tests capture beside its full content. */
enum class CartStateSample(val state: (Locale) -> CartUiState, val opensDialog: Boolean = false) {
    EMPTY({ CartPreviewData.empty }),
    UNAVAILABLE(CartPreviewData::withUnavailable),
    CLEAR_DIALOG(CartPreviewData::clearDialog, opensDialog = true),
    /** Right after a product left the cart: "Undo" shows over the lines, above or beside the summary. */
    UNDO({ locale -> CartPreviewData.content(locale).copy(message = CartMessage.Deleted("Mens Cotton Jacket")) }),
    ;

    val fileName: String get() = name.lowercase(Locale.ROOT)
}
