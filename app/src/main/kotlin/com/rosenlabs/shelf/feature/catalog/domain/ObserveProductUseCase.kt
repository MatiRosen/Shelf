package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.feature.exchangerate.domain.ObserveExchangeRateUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.toArs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** One cached product priced in pesos, or null when it is not in the cache. */
class ObserveProductUseCase @Inject constructor(
    private val products: ProductRepository,
    private val observeExchangeRate: ObserveExchangeRateUseCase,
) {
    operator fun invoke(id: Int): Flow<PricedProduct?> =
        combine(products.observeProduct(id), observeExchangeRate()) { product, rate ->
            product?.let { PricedProduct(it, rate.toArs(it.price)) }
        }
}
