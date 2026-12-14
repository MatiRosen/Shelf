package com.rosenlabs.shelf.feature.cart.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** A DAO whose every read and write of an item throws [failure], as Room does when the disk is full. */
class FailingCartDao(private val failure: Throwable) : CartDao() {

    override fun observeAll(): Flow<List<CartItemEntity>> = flowOf(emptyList())

    override suspend fun find(productId: Int): CartItemEntity? = throw failure

    override suspend fun upsert(item: CartItemEntity) = throw failure

    override suspend fun delete(productId: Int) = throw failure

    override suspend fun clear() = throw failure
}
