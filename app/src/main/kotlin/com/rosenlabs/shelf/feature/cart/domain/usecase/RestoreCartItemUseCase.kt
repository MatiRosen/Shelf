package com.rosenlabs.shelf.feature.cart.domain.usecase

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.domain.map
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.repository.CartRepository
import javax.inject.Inject

/** Puts back an item a removal took out, with its units and its place. */
class RestoreCartItemUseCase @Inject constructor(private val repository: CartRepository) {

    suspend operator fun invoke(item: CartItem): DataResult<Unit> = repository.update(item.productId) { item }.map { }
}
