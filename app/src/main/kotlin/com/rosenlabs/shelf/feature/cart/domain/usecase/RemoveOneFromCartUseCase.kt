package com.rosenlabs.shelf.feature.cart.domain.usecase

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.domain.map
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.repository.CartRepository
import javax.inject.Inject

/** Takes one unit out. Returns the item when that was its last unit and it left the cart, so it can be restored. */
class RemoveOneFromCartUseCase @Inject constructor(private val repository: CartRepository) {

    suspend operator fun invoke(productId: Int): DataResult<CartItem?> =
        repository.update(productId) { it?.minusOne() }.map { before -> before?.takeIf { it.minusOne() == null } }
}
