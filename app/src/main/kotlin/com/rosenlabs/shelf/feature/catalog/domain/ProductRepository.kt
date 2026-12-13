package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.core.domain.DataResult
import kotlinx.coroutines.flow.Flow

/**
 * The catalog's products: observed from the local cache, refreshed from the network.
 *
 * The flows follow the Observer pattern (https://refactoring.guru/es/design-patterns/observer): the screens
 * subscribe to the cache and are told about every change, wherever it came from.
 */
interface ProductRepository {

    fun observeProducts(): Flow<List<Product>>

    /** Emits at once, then after every change to the cached products. */
    fun observeChanges(): Flow<Unit>

    /** The categories of every cached product, and how many products are cached and match [query]. */
    suspend fun overview(query: CatalogQuery): CatalogOverview

    /** The products that match [query], in its order: [limit] at most, after skipping the first [offset]. */
    suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product>

    fun observeProduct(id: Int): Flow<Product?>

    /** Replaces the cached products with the network's. */
    suspend fun refresh(): DataResult<Unit>
}
