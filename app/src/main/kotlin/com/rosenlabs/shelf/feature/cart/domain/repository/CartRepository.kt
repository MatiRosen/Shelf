package com.rosenlabs.shelf.feature.cart.domain.repository

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import kotlinx.coroutines.flow.Flow

/**
 * The cart's items, kept on the device.
 *
 * [observeItems] follows the Observer pattern (https://refactoring.guru/es/design-patterns/observer): the cart screen
 * and the catalog's controls subscribe to the items and are told about every change, whichever screen made it.
 *
 * Repository pattern (Martin Fowler, Patterns of Enterprise Application Architecture), see docs/design-patterns.md.
 */
interface CartRepository {

    /** The items in the order they were added. Emits at once, then after every change. */
    fun observeItems(): Flow<List<CartItem>>

    /**
     * Replaces the item of [productId] with what [change] makes of it; null takes the product out. The read and the
     * write run in one transaction, so two quick taps never lose a unit. Returns the item as it was before, or
     * `DataError.UNEXPECTED` when it cannot be stored.
     */
    suspend fun update(productId: Int, change: (CartItem?) -> CartItem?): DataResult<CartItem?>

    /** Takes every product out of the cart. */
    suspend fun clear(): DataResult<Unit>
}
