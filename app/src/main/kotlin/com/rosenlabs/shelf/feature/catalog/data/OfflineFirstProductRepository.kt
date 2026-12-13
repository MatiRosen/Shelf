package com.rosenlabs.shelf.feature.catalog.data

import android.database.sqlite.SQLiteException
import com.rosenlabs.shelf.core.dispatchers.DefaultDispatcher
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.network.networkResult
import com.rosenlabs.shelf.feature.catalog.domain.Product
import com.rosenlabs.shelf.feature.catalog.domain.ProductRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Keeps FakeStore's products in Room, which the app observes; the network only refreshes it (CLAUDE.md rule 12).
 *
 * Repository pattern (Martin Fowler, Patterns of Enterprise Application Architecture), see docs/design-patterns.md.
 */
class OfflineFirstProductRepository @Inject constructor(
    private val api: FakeStoreApi,
    private val dao: ProductDao,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ProductRepository {

    override fun observeProducts(): Flow<List<Product>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeProduct(id: Int): Flow<Product?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun refresh(): DataResult<Unit> =
        when (val result = networkResult { api.products() }) {
            is DataResult.Success -> store(result.value)
            is DataResult.Failure -> result
        }

    /** Replaces the cache with [products]. A write Room refuses (a full disk, a repeated id) is an unexpected error. */
    private suspend fun store(products: List<ProductDto>): DataResult<Unit> =
        try {
            // Off the main thread: with thousands of products, mapping the whole answer takes a while.
            val entities = withContext(defaultDispatcher) { products.map { it.toEntity() } }
            dao.replaceAll(entities)
            DataResult.Success(Unit)
        } catch (expected: SQLiteException) {
            DataResult.Failure(DataError.UNEXPECTED)
        }
}
