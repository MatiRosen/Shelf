package com.rosenlabs.shelf.feature.cart.presentation.screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rosenlabs.shelf.core.dispatchers.DefaultDispatcher
import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.model.CartLine
import com.rosenlabs.shelf.feature.cart.domain.model.PricedCart
import com.rosenlabs.shelf.feature.cart.domain.usecase.AddToCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.ClearCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.DeleteFromCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.ObserveCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.RemoveOneFromCartUseCase
import com.rosenlabs.shelf.feature.cart.domain.usecase.RestoreCartItemUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * The cart screen's state holder. It turns the user's actions into the cart's use cases, offers to undo a removal
 * until its snackbar goes away, and asks before clearing.
 */
@Suppress("LongParameterList") // One use case per action, the formatter and the dispatcher: a wrapper would hide them.
@HiltViewModel
class CartViewModel @Inject constructor(
    observeCart: ObserveCartUseCase,
    private val addToCart: AddToCartUseCase,
    private val removeOneFromCart: RemoveOneFromCartUseCase,
    private val deleteFromCart: DeleteFromCartUseCase,
    private val restoreCartItem: RestoreCartItemUseCase,
    private val clearCart: ClearCartUseCase,
    private val priceFormatter: PriceFormatter,
    @param:DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val locale = MutableStateFlow(Locale.getDefault())
    private val showsClearDialog = MutableStateFlow(false)
    private val message = MutableStateFlow<CartMessage?>(null)

    /** The item the last removal took out, while its snackbar offers to undo it. */
    private var removed: CartItem? = null

    private val body = combine(observeCart(), locale) { cart, locale -> cart.toBody(locale) }.flowOn(defaultDispatcher)

    val uiState: StateFlow<CartUiState> = combine(body, showsClearDialog, message, ::CartUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CartUiState())

    fun onLocaleChanged(locale: Locale) {
        this.locale.value = locale
    }

    fun onAction(action: CartAction) {
        when (action) {
            is CartAction.AddOne -> write { addToCart(action.productId) }
            is CartAction.RemoveOne -> remove(action.productId) { removeOneFromCart(action.productId) }
            is CartAction.Delete -> remove(action.productId) { deleteFromCart(action.productId) }
            CartAction.Undo -> undo()
            CartAction.MessageShown -> {
                message.value = null
                removed = null
            }
            CartAction.ClearRequested -> showsClearDialog.value = true
            CartAction.ClearDismissed -> showsClearDialog.value = false
            CartAction.ClearConfirmed -> {
                showsClearDialog.value = false
                write { clearCart() }
            }
            CartAction.Checkout -> message.value = CartMessage.ComingSoon
        }
    }

    private fun write(block: suspend () -> DataResult<*>) {
        viewModelScope.launch {
            if (block() is DataResult.Failure) message.value = CartMessage.WriteFailed
        }
    }

    /** Runs a removal. When the product left the cart, keeps its item and offers to undo it. */
    private fun remove(productId: Int, block: suspend () -> DataResult<CartItem?>) {
        val title = (uiState.value.body as? CartBody.Content)?.lines?.firstOrNull { it.productId == productId }?.title
        viewModelScope.launch {
            when (val result = block()) {
                is DataResult.Success -> result.value?.let { item ->
                    removed = item
                    message.value = CartMessage.Deleted(title.orEmpty())
                }
                is DataResult.Failure -> message.value = CartMessage.WriteFailed
            }
        }
    }

    private fun undo() {
        val item = removed ?: return
        removed = null
        message.value = null
        write { restoreCartItem(item) }
    }

    private fun PricedCart.toBody(locale: Locale): CartBody =
        if (lines.isEmpty()) {
            CartBody.Empty
        } else {
            CartBody.Content(
                lines = lines.map { it.toItem(locale) },
                unavailableCount = unavailableCount,
                summary = CartSummary(units, priceFormatter.format(total, locale), rate.toRateLine(locale)),
            )
        }

    private fun CartLine.toItem(locale: Locale): CartLineItem = when (this) {
        is CartLine.Available -> CartLineItem.Available(
            productId = item.productId,
            title = product.title,
            imageUrl = product.imageUrl,
            quantity = item.quantity,
            canAddOne = item.canAddOne,
            unitPriceText = priceFormatter.format(unitPrice, locale),
            subtotalText = priceFormatter.format(subtotal, locale),
        )
        is CartLine.Unavailable -> CartLineItem.Unavailable(item.productId, product.title, product.imageUrl)
    }

    private fun ExchangeRate.toRateLine(locale: Locale): CartRateLine {
        val rateText = priceFormatter.format(Money(arsPerUsd, Currency.ARS), locale)
        return when (this) {
            is ExchangeRate.Live -> CartRateLine.Live(rateText, provider)
            is ExchangeRate.Reference -> CartRateLine.Reference(rateText)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
