package com.rosenlabs.shelf.feature.cart.domain.repository

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The cart in memory, ordered as Room orders it. [failure] makes every write fail. */
class FakeCartRepository : CartRepository {

    val items = MutableStateFlow<List<CartItem>>(emptyList())
    var failure: DataError? = null

    override fun observeItems(): Flow<List<CartItem>> =
        items.map { all -> all.sortedWith(compareBy<CartItem> { it.addedAt }.thenBy { it.productId }) }

    override suspend fun update(productId: Int, change: (CartItem?) -> CartItem?): DataResult<CartItem?> {
        failure?.let { return DataResult.Failure(it) }
        val before = items.value.firstOrNull { it.productId == productId }
        items.value = items.value.filter { it.productId != productId } + listOfNotNull(change(before))
        return DataResult.Success(before)
    }

    override suspend fun clear(): DataResult<Unit> {
        failure?.let { return DataResult.Failure(it) }
        items.value = emptyList()
        return DataResult.Success(Unit)
    }
}
