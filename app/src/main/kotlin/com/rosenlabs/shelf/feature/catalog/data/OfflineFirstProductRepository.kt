package com.rosenlabs.shelf.feature.catalog.data

import android.database.sqlite.SQLiteException
import com.rosenlabs.shelf.core.dispatchers.DefaultDispatcher
import com.rosenlabs.shelf.core.dispatchers.IoDispatcher
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.network.networkResult
import com.rosenlabs.shelf.feature.catalog.data.local.CatalogDatabase
import com.rosenlabs.shelf.feature.catalog.data.local.ProductEntity
import com.rosenlabs.shelf.feature.catalog.data.remote.FakeStoreApi
import com.rosenlabs.shelf.feature.catalog.data.remote.ProductDto
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import com.rosenlabs.shelf.feature.catalog.domain.model.toSearchKey
import com.rosenlabs.shelf.feature.catalog.domain.repository.ProductRepository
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
    private val database: CatalogDatabase,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ProductRepository {

    private val dao = database.productDao()
    private val search = database.productSearchDao()

    override fun observeChanges(): Flow<Unit> = database.invalidationTracker.createFlow(ProductEntity.TABLE).map { }

    override suspend fun overview(query: CatalogQuery): CatalogOverview =
        search.overview(query.category, query.likePattern())

    override suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product> {
        val pattern = query.likePattern()
        val entities = when (query.sort) {
            ProductSort.TITLE_ASCENDING -> search.byTitleAscending(query.category, pattern, offset, limit)
            ProductSort.TITLE_DESCENDING -> search.byTitleDescending(query.category, pattern, offset, limit)
            ProductSort.PRICE_ASCENDING -> search.byPriceAscending(query.category, pattern, offset, limit)
            ProductSort.PRICE_DESCENDING -> search.byPriceDescending(query.category, pattern, offset, limit)
        }
        return entities.map { it.toDomain() }
    }

    override fun observeProduct(id: Int): Flow<Product?> = dao.observe(id).map { it?.toDomain() }

    override fun observeProducts(ids: Set<Int>): Flow<List<Product>> =
        dao.observeByIds(ids).map { products -> products.map { it.toDomain() } }

    override suspend fun refresh(): DataResult<Unit> =
        when (val result = networkResult(ioDispatcher) { api.products() }) {
            is DataResult.Success -> store(result.value)
            is DataResult.Failure -> result
        }

    /**
     * Stores [products] as the catalog: the ones missing from them become discontinued. A write Room refuses (a full
     * disk) is an unexpected error.
     */
    private suspend fun store(products: List<ProductDto>): DataResult<Unit> =
        try {
            // Off the main thread: with thousands of products, mapping the whole answer takes a while.
            val entities = withContext(defaultDispatcher) { products.map { it.toEntity() } }
            dao.storeRefresh(entities)
            DataResult.Success(Unit)
        } catch (expected: SQLiteException) {
            DataResult.Failure(DataError.UNEXPECTED)
        }
}

/** The LIKE pattern of this query's search: its search key anywhere in the title, with LIKE's wildcards escaped. */
private fun CatalogQuery.likePattern(): String {
    val key = search.toSearchKey().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
    return "%$key%"
}
