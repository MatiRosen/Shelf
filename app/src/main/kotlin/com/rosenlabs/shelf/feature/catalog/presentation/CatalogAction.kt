package com.rosenlabs.shelf.feature.catalog.presentation

import com.rosenlabs.shelf.feature.catalog.domain.ProductSort

/** What the user does on the catalog screen. */
sealed interface CatalogAction {
    data class SearchChanged(val text: String) : CatalogAction

    /** [category] null selects every category. */
    data class CategorySelected(val category: String?) : CatalogAction

    data class SortSelected(val sort: ProductSort) : CatalogAction

    /** Clears the search and the category. The order stays. */
    data object ClearFilters : CatalogAction

    data object Refresh : CatalogAction

    data object RefreshErrorShown : CatalogAction
}
