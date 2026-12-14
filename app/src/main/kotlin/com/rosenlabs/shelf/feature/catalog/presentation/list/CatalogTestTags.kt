package com.rosenlabs.shelf.feature.catalog.presentation.list

import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import java.util.Locale

/** Test tags of the catalog screen (CLAUDE.md rule 10). */
object CatalogTestTags {
    const val SCREEN = "catalog_screen"
    const val SORT_BUTTON = "catalog_sort_button"
    const val SEARCH_FIELD = "catalog_search_field"
    const val SEARCH_CLEAR = "catalog_search_clear"
    const val CATEGORY_CHIPS = "catalog_category_chips"
    const val CATEGORY_ALL = "catalog_category_all"
    const val RATE_LINE = "catalog_rate_line"
    const val RATE_RETRY_BUTTON = "catalog_rate_retry_button"
    const val RATE_OFFLINE_ICON = "catalog_rate_offline_icon"
    const val PRODUCT_GRID = "catalog_product_grid"
    const val LOADING = "catalog_loading"
    const val ERROR = "catalog_error"
    const val RETRY_BUTTON = "catalog_retry_button"
    const val EMPTY = "catalog_empty"
    const val NO_RESULTS = "catalog_no_results"
    const val CLEAR_FILTERS_BUTTON = "catalog_clear_filters_button"
    const val SNACKBAR = "catalog_snackbar"

    fun productItem(id: Int) = "catalog_product_item_$id"

    fun productPrice(id: Int) = "catalog_product_price_$id"

    /** `men's clothing` → `catalog_category_men_s_clothing`. */
    fun category(slug: String) = "catalog_category_" + slug.lowercase(Locale.ROOT).replace(NOT_ALPHANUMERIC, "_")

    fun sort(sort: ProductSort) = "catalog_sort_" + sort.name.lowercase(Locale.ROOT)

    private val NOT_ALPHANUMERIC = Regex("[^a-z0-9]+")
}
