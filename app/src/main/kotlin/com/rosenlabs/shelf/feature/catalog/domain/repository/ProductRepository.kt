package com.rosenlabs.shelf.feature.catalog.domain.repository

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import kotlinx.coroutines.flow.Flow

/**
 * The catalog's products: observed from the local cache, refreshed from the network.
 *
 * The flows follow the Observer pattern (https://refactoring.guru/es/design-patterns/observer): the screens
 * subscribe to the cache and are told about every change, wherever it came from.
 */
interface ProductRepository {

    /** Emits at once, then after every change to the cached products. */
    fun observeChanges(): Flow<Unit>

    /** The categories of the products on sale, and how many are on sale and match [query]. */
    suspend fun overview(query: CatalogQuery): CatalogOverview

    /** The products on sale that match [query], in its order: [limit] at most, after skipping the first [offset]. */
    suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product>

    /** A product on sale, or null when it is not cached or discontinued. */
    fun observeProduct(id: Int): Flow<Product?>

    /** The cached products with these [ids], discontinued ones included. Ids that are not cached are left out. */
    fun observeProducts(ids: Set<Int>): Flow<List<Product>>

    /** Stores the network's products as the ones on sale; cached products it no longer returns become discontinued. */
    suspend fun refresh(): DataResult<Unit>
}
