package com.rosenlabs.shelf.feature.catalog.domain.model

/**
 * What the user is looking for: a search text, a category ([category] null means every one) and an order.
 *
 * A product matches when its title's search key ([toSearchKey]) contains the search's, and it is in the category.
 * The description is not searched. In every order, ties keep the id order.
 */
data class CatalogQuery(
    val search: String = "",
    val category: String? = null,
    val sort: ProductSort = ProductSort.TITLE_ASCENDING,
)

/** The orders the catalog offers. Price order uses the dollar price: it is the same order as in pesos. */
enum class ProductSort { TITLE_ASCENDING, TITLE_DESCENDING, PRICE_ASCENDING, PRICE_DESCENDING }
