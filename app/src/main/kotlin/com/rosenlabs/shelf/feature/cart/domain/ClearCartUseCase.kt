package com.rosenlabs.shelf.feature.cart.domain

import com.rosenlabs.shelf.core.domain.DataResult
import javax.inject.Inject

/** Takes every product out of the cart. */
class ClearCartUseCase @Inject constructor(private val repository: CartRepository) {

    suspend operator fun invoke(): DataResult<Unit> = repository.clear()
}
