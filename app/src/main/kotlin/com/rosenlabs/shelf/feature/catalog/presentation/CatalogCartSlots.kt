package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.compose.runtime.Composable

/**
 * What the app shell puts in the catalog for the cart. The catalog only lays the slots out and never imports the cart:
 * the cart reads the catalog's domain, so importing it back would make a cycle between features. Empty by default, so
 * the catalog's own tests and previews need no cart.
 */
data class CatalogCartSlots(
    /** After the sort button in the top bar, in every state of the catalog. */
    val topBarAction: @Composable () -> Unit = {},
    /** Over the bottom-end corner of each card's photo, for the product with that id. */
    val cardControl: @Composable (productId: Int) -> Unit = {},
    /** Under the price in the product detail, for the product with that id. */
    val detailControl: @Composable (productId: Int) -> Unit = {},
)
