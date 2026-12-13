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

    fun observeProduct(id: Int): Flow<Product?>

    /** Replaces the cached products with the network's. */
    suspend fun refresh(): DataResult<Unit>
}
