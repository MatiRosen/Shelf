package com.rosenlabs.shelf.feature.cart.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

/** A product in the cart. Only its id: the product itself is read from the catalog. */
@Entity(tableName = CartItemEntity.TABLE)
data class CartItemEntity(@PrimaryKey val productId: Int, val quantity: Int, val addedAt: Instant) {
    companion object {
        const val TABLE = "cart_items"
    }
}
