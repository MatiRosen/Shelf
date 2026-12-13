package com.rosenlabs.shelf.feature.catalog.domain

import java.text.Normalizer
import java.util.Locale

/** What the user is looking for: a search text, a category ([category] null means every one) and an order. */
data class CatalogQuery(
    val search: String = "",
    val category: String? = null,
    val sort: ProductSort = ProductSort.TITLE_ASCENDING,
)

/** The orders the catalog offers. Price order uses the dollar price: it is the same order as in pesos. */
enum class ProductSort { TITLE_ASCENDING, TITLE_DESCENDING, PRICE_ASCENDING, PRICE_DESCENDING }

/**
 * The products that match [query], in its order. The search looks at the title only, by substring, ignoring case,
 * accents and surrounding spaces; it combines with the category. Ties keep the id order.
 */
fun List<Product>.matching(query: CatalogQuery): List<Product> {
    val search = query.search.searchKey()
    return filter { query.category == null || it.category == query.category }
        .filter { search.isEmpty() || it.title.searchKey().contains(search) }
        .sortedWith(query.sort.comparator())
}

/** Every distinct category of these products, sorted. */
fun List<Product>.categories(): List<String> = map { it.category }.distinct().sorted()

private fun ProductSort.comparator(): Comparator<Product> = when (this) {
    ProductSort.TITLE_ASCENDING -> compareBy<Product> { it.title.searchKey() }.thenBy { it.id }
    ProductSort.TITLE_DESCENDING -> compareByDescending<Product> { it.title.searchKey() }.thenBy { it.id }
    ProductSort.PRICE_ASCENDING -> compareBy<Product> { it.price.amount }.thenBy { it.id }
    ProductSort.PRICE_DESCENDING -> compareByDescending<Product> { it.price.amount }.thenBy { it.id }
}

private val combiningMarks = Regex("\\p{Mn}+")

private fun String.searchKey(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(combiningMarks, "").lowercase(Locale.ROOT)
