package com.rosenlabs.shelf.feature.cart.domain

import com.rosenlabs.shelf.core.domain.DataResult
import javax.inject.Inject

/** Takes a product out of the cart. Returns its item, so it can be restored. */
class DeleteFromCartUseCase @Inject constructor(private val repository: CartRepository) {

    suspend operator fun invoke(productId: Int): DataResult<CartItem?> = repository.update(productId) { null }
}
