package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Keeps the cached products: stores each refresh and observes them. */
@Dao
abstract class ProductDao {

    /** A product on sale, or null. */
    @Query("SELECT * FROM products WHERE id = :id AND discontinued = 0")
    abstract fun observe(id: Int): Flow<ProductEntity?>

    /** The products with these [ids], discontinued ones included. */
    @Query("SELECT * FROM products WHERE id IN (:ids)")
    abstract fun observeByIds(ids: Collection<Int>): Flow<List<ProductEntity>>

    /**
     * Stores a refresh in one transaction: every product is marked discontinued, then the API's are stored on sale.
     * A product FakeStore no longer returns stays, discontinued, so a cart can still name it.
     */
    @Transaction
    open suspend fun storeRefresh(products: List<ProductEntity>) {
        discontinueAll()
        upsertAll(products)
    }

    @Query("UPDATE products SET discontinued = 1")
    abstract suspend fun discontinueAll()

    @Upsert
    abstract suspend fun upsertAll(products: List<ProductEntity>)
}
