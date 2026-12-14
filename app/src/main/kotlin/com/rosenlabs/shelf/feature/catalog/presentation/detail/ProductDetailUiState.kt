package com.rosenlabs.shelf.feature.catalog.presentation.detail

import com.rosenlabs.shelf.feature.catalog.presentation.CategoryLabel

/** What the product detail shows. */
sealed interface ProductDetailUiState {
    data object Loading : ProductDetailUiState

    /** The product is not in the cache: a refresh removed it while it was open. */
    data object NotFound : ProductDetailUiState

    data class Content(val product: ProductDetail) : ProductDetailUiState
}

/** A product as the detail shows it, with its price and rating formatted for the app's language. */
data class ProductDetail(
    val id: Int,
    val title: String,
    val priceText: String,
    val imageUrl: String,
    val category: CategoryLabel,
    val ratingText: String,
    val ratingCount: Int,
    val description: String,
)
