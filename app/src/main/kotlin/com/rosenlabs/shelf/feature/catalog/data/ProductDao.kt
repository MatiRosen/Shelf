package com.rosenlabs.shelf.feature.catalog.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Keeps the cached products: replaces them after a refresh and observes them. */
@Dao
abstract class ProductDao {

    @Query("SELECT * FROM products ORDER BY id")
    abstract fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    abstract fun observe(id: Int): Flow<ProductEntity?>

    /** Replaces the cache in one transaction, so products the API no longer returns disappear. */
    @Transaction
    open suspend fun replaceAll(products: List<ProductEntity>) {
        deleteAll()
        insertAll(products)
    }

    @Query("DELETE FROM products")
    abstract suspend fun deleteAll()

    @Insert
    abstract suspend fun insertAll(products: List<ProductEntity>)

}
