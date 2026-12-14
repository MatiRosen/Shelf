package com.rosenlabs.shelf.feature.cart.domain

import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.domain.map
import javax.inject.Inject
import kotlin.time.Clock

/** Adds one unit of a product, up to [CartItem.MAX_QUANTITY]. A new product goes to the end of the cart. */
class AddToCartUseCase @Inject constructor(private val repository: CartRepository, private val clock: Clock) {

    suspend operator fun invoke(productId: Int): DataResult<Unit> =
        repository.update(productId) { item -> item?.plusOne() ?: CartItem(productId, 1, clock.now()) }.map { }
}
