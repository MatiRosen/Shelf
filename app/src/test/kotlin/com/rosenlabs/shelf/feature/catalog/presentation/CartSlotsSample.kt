package com.rosenlabs.shelf.feature.catalog.presentation

import com.rosenlabs.shelf.feature.cart.presentation.controls.CardCartControl
import com.rosenlabs.shelf.feature.cart.presentation.controls.CartButton
import com.rosenlabs.shelf.feature.cart.presentation.controls.ProductCartControl
import com.rosenlabs.shelf.feature.cart.presentation.controls.ProductInCart

/**
 * The cart's controls as the app shell puts them in the catalog, with fixed counts, so the catalog's screenshots show
 * what the user sees. [quantities] are the units of each product id in the cart; an empty map is an empty cart. Test
 * code only: the catalog's production code never imports the cart.
 */
fun cartSlotsSample(quantities: Map<Int, Int> = mapOf(1 to 2), unavailableCount: Int = 0) = CatalogCartSlots(
    topBarAction = { CartButton(quantities.values.sum(), unavailableCount, onClick = {}) },
    cardControl = { id, title -> CardCartControl(id, title, inCart(id, quantities), onAdd = {}, onRemoveOne = {}) },
    detailControl = { id -> ProductCartControl(id, inCart(id, quantities), onAdd = {}, onRemoveOne = {}) },
)

private fun inCart(id: Int, quantities: Map<Int, Int>) =
    ProductInCart(quantity = quantities[id] ?: 0, canAddOne = true, title = "Fjallraven Backpack")
