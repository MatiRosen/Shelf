package com.rosenlabs.shelf.feature.catalog.domain.repository

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import com.rosenlabs.shelf.feature.catalog.domain.model.toSearchKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * The catalog's products in memory, filtered and sorted in Kotlin the way Room does it in SQL. Discontinued products
 * are only found by id, as in Room.
 */
class FakeProductRepository : ProductRepository {

    val products = MutableStateFlow<List<Product>>(emptyList())
    var refreshResult: DataResult<Unit> = DataResult.Success(Unit)

    /** When set, `refresh()` waits for it, so a test can look at the app while a refresh runs. */
    var refreshGate: CompletableDeferred<Unit>? = null
    var refreshCount = 0
        private set

    /** How many times something started to collect [observeProducts]. */
    var productsSubscriptions = 0
        private set

    override fun observeChanges(): Flow<Unit> = products.map { }

    override suspend fun overview(query: CatalogQuery): CatalogOverview = onSale().let { all ->
        CatalogOverview(all.categories(), catalogSize = all.size, matchCount = all.matching(query).size)
    }

    override suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product> =
        onSale().matching(query).drop(offset).take(limit)

    override fun observeProduct(id: Int): Flow<Product?> =
        products.map { all -> all.firstOrNull { it.id == id && !it.isDiscontinued } }

    override fun observeProducts(ids: Set<Int>): Flow<List<Product>> =
        products.map { all -> all.filter { it.id in ids } }.onStart { productsSubscriptions++ }

    override suspend fun refresh(): DataResult<Unit> {
        refreshCount++
        refreshGate?.await()
        return refreshResult
    }

    private fun onSale(): List<Product> = products.value.filterNot { it.isDiscontinued }
}

/**
 * The products that match [query], in its order, as the app's SQL finds them: [ProductRepositoryContract] runs
 * against both, so they agree.
 */
private fun List<Product>.matching(query: CatalogQuery): List<Product> {
    val search = query.search.toSearchKey()
    return filter { query.category == null || it.category == query.category }
        .filter { search.isEmpty() || it.title.toSearchKey().contains(search) }
        .sortedWith(query.sort.comparator())
}

/** Every distinct category of these products, sorted. */
private fun List<Product>.categories(): List<String> = map { it.category }.distinct().sorted()

private fun ProductSort.comparator(): Comparator<Product> = when (this) {
    ProductSort.TITLE_ASCENDING -> compareBy<Product> { it.title.toSearchKey() }.thenBy { it.id }
    ProductSort.TITLE_DESCENDING -> compareByDescending<Product> { it.title.toSearchKey() }.thenBy { it.id }
    ProductSort.PRICE_ASCENDING -> compareBy<Product> { it.price.amount }.thenBy { it.id }
    ProductSort.PRICE_DESCENDING -> compareByDescending<Product> { it.price.amount }.thenBy { it.id }
}
