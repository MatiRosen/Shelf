package com.rosenlabs.shelf.feature.cart.presentation.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/*
 * The cart's controls connected to CartControlsViewModel. The app shell puts them in the catalog's slots; they all get
 * the catalog destination's ViewModel, so they agree.
 */

/** The top bar's cart button, with the cart's counts. */
@Composable
fun CartButtonRoute(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CartControlsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CartButton(state.units, state.unavailableCount, onClick, modifier)
}

/** A product card's add button or stepper. */
@Composable
fun CardCartControlRoute(
    productId: Int,
    title: String,
    modifier: Modifier = Modifier,
    viewModel: CartControlsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CardCartControl(
        productId = productId,
        title = title,
        inCart = state.productInCart(productId),
        onAdd = { viewModel.addOne(productId) },
        onRemoveOne = { viewModel.removeOne(productId) },
        modifier = modifier,
    )
}

/** The product detail's add button or stepper. */
@Composable
fun ProductCartControlRoute(
    productId: Int,
    modifier: Modifier = Modifier,
    viewModel: CartControlsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductCartControl(
        productId = productId,
        inCart = state.productInCart(productId),
        onAdd = { viewModel.addOne(productId) },
        onRemoveOne = { viewModel.removeOne(productId) },
        modifier = modifier,
    )
}
