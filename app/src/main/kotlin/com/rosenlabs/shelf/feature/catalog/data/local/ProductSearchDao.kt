package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.rosenlabs.shelf.feature.catalog.data.OfflineFirstProductRepository
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview

/**
 * Reads the cached products on sale that a catalog query matches, one page at a time and in the query's order, and
 * the overview around them. Every order ends with the id, so a page always holds the same products. The category
 * and the pattern are the query's, as [OfflineFirstProductRepository] builds them.
 */
@Dao
abstract class ProductSearchDao {

    @Query("SELECT * FROM products $MATCHING ORDER BY searchTitle ASC, id ASC LIMIT :limit OFFSET :offset")
    abstract suspend fun byTitleAscending(
        category: String?,
        pattern: String,
        offset: Int,
        limit: Int,
    ): List<ProductEntity>

    @Query("SELECT * FROM products $MATCHING ORDER BY searchTitle DESC, id ASC LIMIT :limit OFFSET :offset")
    abstract suspend fun byTitleDescending(
        category: String?,
        pattern: String,
        offset: Int,
        limit: Int,
    ): List<ProductEntity>

    @Query("SELECT * FROM products $MATCHING ORDER BY priceUsdCents ASC, id ASC LIMIT :limit OFFSET :offset")
    abstract suspend fun byPriceAscending(
        category: String?,
        pattern: String,
        offset: Int,
        limit: Int,
    ): List<ProductEntity>

    @Query("SELECT * FROM products $MATCHING ORDER BY priceUsdCents DESC, id ASC LIMIT :limit OFFSET :offset")
    abstract suspend fun byPriceDescending(
        category: String?,
        pattern: String,
        offset: Int,
        limit: Int,
    ): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products $MATCHING")
    abstract suspend fun countMatching(category: String?, pattern: String): Int

    @Query("SELECT COUNT(*) FROM products WHERE discontinued = 0")
    abstract suspend fun count(): Int

    @Query("SELECT DISTINCT category FROM products WHERE discontinued = 0 ORDER BY category")
    abstract suspend fun categories(): List<String>

    /** The categories, the cache size and the matches, read in one transaction so they agree. */
    @Transaction
    open suspend fun overview(category: String?, pattern: String): CatalogOverview =
        CatalogOverview(categories(), count(), countMatching(category, pattern))
}

/**
 * The products a query matches: on sale, in its category if it has one, with a search key that is LIKE the pattern.
 * A backslash escapes `%`, `_` and itself in the pattern.
 */
private const val MATCHING =
    "WHERE discontinued = 0 AND (:category IS NULL OR category = :category) " +
        "AND searchTitle LIKE :pattern ESCAPE '\\'"
