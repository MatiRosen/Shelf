package com.rosenlabs.shelf.feature.catalog.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.feature.catalog.domain.model.PricedProduct
import com.rosenlabs.shelf.feature.catalog.domain.usecase.ObserveProductUseCase
import com.rosenlabs.shelf.feature.catalog.presentation.categoryLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import javax.inject.Inject

/**
 * The product detail's state holder. It reads the product from Room by id, so it works offline and shows
 * [ProductDetailUiState.NotFound] if a refresh removes the product while it is open.
 */
@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val observeProduct: ObserveProductUseCase,
    private val priceFormatter: PriceFormatter,
) : ViewModel() {

    private val productId = MutableStateFlow<Int?>(null)
    private val locale = MutableStateFlow(Locale.getDefault())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ProductDetailUiState> = productId
        .filterNotNull()
        .flatMapLatest { id ->
            combine(observeProduct(id), locale) { product, locale ->
                product?.toContent(locale) ?: ProductDetailUiState.NotFound
            }.onStart { emit(ProductDetailUiState.Loading) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ProductDetailUiState.Loading)

    /** Shows the product with [id]. The list-detail layout calls it when the selection changes. */
    fun show(id: Int) {
        productId.value = id
    }

    fun onLocaleChanged(locale: Locale) {
        this.locale.value = locale
    }

    private fun PricedProduct.toContent(locale: Locale) = ProductDetailUiState.Content(
        ProductDetail(
            id = product.id,
            title = product.title,
            priceText = priceFormatter.format(price, locale),
            imageUrl = product.imageUrl,
            category = categoryLabel(product.category),
            ratingText = String.format(locale, RATING_FORMAT, product.rating.rate),
            ratingCount = product.rating.count,
            description = product.description,
        ),
    )

    private companion object {
        const val RATING_FORMAT = "%.1f"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
