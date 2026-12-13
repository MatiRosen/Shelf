package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.core.domain.DataResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeProductRepository : ProductRepository {

    val products = MutableStateFlow<List<Product>>(emptyList())
    var refreshResult: DataResult<Unit> = DataResult.Success(Unit)

    /** When set, `refresh()` waits for it, so a test can look at the app while a refresh runs. */
    var refreshGate: CompletableDeferred<Unit>? = null
    var refreshCount = 0
        private set

    override fun observeProducts(): Flow<List<Product>> = products

    override fun observeChanges(): Flow<Unit> = products.map { }

    override suspend fun overview(query: CatalogQuery): CatalogOverview = products.value.let { all ->
        CatalogOverview(all.categories(), catalogSize = all.size, matchCount = all.matching(query).size)
    }

    override suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product> =
        products.value.matching(query).drop(offset).take(limit)

    override fun observeProduct(id: Int): Flow<Product?> = products.map { all -> all.firstOrNull { it.id == id } }

    override suspend fun refresh(): DataResult<Unit> {
        refreshCount++
        refreshGate?.await()
        return refreshResult
    }
}
