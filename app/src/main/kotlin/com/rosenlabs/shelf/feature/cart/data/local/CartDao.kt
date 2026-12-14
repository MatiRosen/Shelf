package com.rosenlabs.shelf.feature.cart.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Keeps the cart's items. */
@Dao
abstract class CartDao {

    /** Every item, by the time it was added and then by product, so the order never changes. */
    @Query("SELECT * FROM cart_items ORDER BY addedAt ASC, productId ASC")
    abstract fun observeAll(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE productId = :productId")
    abstract suspend fun find(productId: Int): CartItemEntity?

    @Upsert
    abstract suspend fun upsert(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    abstract suspend fun delete(productId: Int)

    @Query("DELETE FROM cart_items")
    abstract suspend fun clear()

    /**
     * Reads the item, stores what [change] makes of it (null deletes it) and returns it as it was, all in one
     * transaction: two quick taps never lose a unit.
     */
    @Transaction
    open suspend fun update(productId: Int, change: (CartItemEntity?) -> CartItemEntity?): CartItemEntity? {
        val before = find(productId)
        val after = change(before)
        if (after == null) delete(productId) else upsert(after)
        return before
    }
}
