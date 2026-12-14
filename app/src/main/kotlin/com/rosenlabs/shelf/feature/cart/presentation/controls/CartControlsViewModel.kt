package com.rosenlabs.shelf.feature.cart.presentation.controls

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rosenlabs.shelf.core.dispatchers.DefaultDispatcher
import com.rosenlabs.shelf.feature.cart.domain.model.PricedCart
import com.rosenlabs.shelf.feature.cart.domain.usecase.AddToCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.ObserveCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.RemoveOneFromCartUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The state of the cart's controls that the app shell puts in the catalog. The top bar's button, every card and the
 * detail share one instance, the catalog destination's. A write that fails changes nothing on screen: the count stays
 * as it was.
 */
@HiltViewModel
class CartControlsViewModel @Inject constructor(
    observeCart: ObserveCartUseCase,
    private val addToCart: AddToCartUseCase,
    private val removeOneFromCart: RemoveOneFromCartUseCase,
    @param:DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    val uiState: StateFlow<CartControlsUiState> = observeCart()
        .map { it.toControls() }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CartControlsUiState())

    fun addOne(productId: Int) {
        viewModelScope.launch { addToCart(productId) }
    }

    fun removeOne(productId: Int) {
        viewModelScope.launch { removeOneFromCart(productId) }
    }

    private fun PricedCart.toControls() = CartControlsUiState(
        units = units,
        unavailableCount = unavailableCount,
        products = lines.associate { line ->
            line.item.productId to ProductInCart(line.item.quantity, line.item.canAddOne, line.product.title)
        },
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
