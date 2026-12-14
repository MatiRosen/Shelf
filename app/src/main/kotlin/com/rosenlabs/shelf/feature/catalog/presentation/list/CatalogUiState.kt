package com.rosenlabs.shelf.feature.catalog.presentation.list

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import com.rosenlabs.shelf.feature.catalog.presentation.CategoryLabel

/** Everything the catalog screen shows. Prices and rates come formatted for the app's language. */
data class CatalogUiState(
    val search: String = "",
    val selectedCategory: String? = null,
    val sort: ProductSort = ProductSort.TITLE_ASCENDING,
    val categories: List<CategoryChip> = emptyList(),
    val body: CatalogBody = CatalogBody.Loading,
    val rateLine: RateLine? = null,
    val isRefreshing: Boolean = false,
    /** A refresh that failed while products were shown. The screen shows it once, then sends `RefreshErrorShown`. */
    val refreshError: DataError? = null,
)

/** The main area of the catalog screen (see the screen states table in the catalog plan). */
sealed interface CatalogBody {
    /** Nothing cached yet, and the first refresh is running. */
    data object Loading : CatalogBody

    /** Nothing cached, and the products could not be loaded. */
    data class Error(val error: DataError) : CatalogBody

    /** The API returned no products. */
    data object EmptyCatalog : CatalogBody

    /** Products are cached, but none matches the search and the category. */
    data object NoResults : CatalogBody

    /** Some products match. The list shows them page by page, from `CatalogViewModel.products`. */
    data object Products : CatalogBody
}

/** A product card: photo, title and price in pesos. */
data class ProductItem(val id: Int, val title: String, val priceText: String, val imageUrl: String)

/** A category filter chip. [slug] is FakeStore's category. */
data class CategoryChip(val slug: String, val label: CategoryLabel, val isSelected: Boolean)

/** The line that says which dollar rate the prices use. */
sealed interface RateLine {
    val rateText: String

    /** A live rate from [provider], fetched [age] ago. [isOffline]: the last refresh had no connection. */
    data class Live(
        override val rateText: String,
        val provider: String,
        val age: Age,
        val isOffline: Boolean,
    ) : RateLine

    /** The reference rate: no live rate was ever fetched. */
    data class Reference(override val rateText: String) : RateLine
}
