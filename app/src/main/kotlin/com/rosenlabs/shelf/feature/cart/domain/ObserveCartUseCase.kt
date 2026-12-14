package com.rosenlabs.shelf.feature.cart.domain

import com.rosenlabs.shelf.feature.catalog.domain.Product
import com.rosenlabs.shelf.feature.catalog.domain.ProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.ObserveExchangeRateUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.toArs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

/**
 * The cart priced in pesos: its items, their products from the catalog and the rate in use. It follows all three, so
 * a refresh of the catalog or of the rate shows in the cart at once.
 */
class ObserveCartUseCase @Inject constructor(
    private val cart: CartRepository,
    private val products: ProductRepository,
    private val observeExchangeRate: ObserveExchangeRateUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<PricedCart> = cart.observeItems().flatMapLatest { items ->
        combine(products.observeProducts(items.map { it.productId }.toSet()), observeExchangeRate()) { found, rate ->
            val byId = found.associateBy { it.id }
            // Since schema 3 the catalog never deletes a product, so every item finds its product.
            PricedCart(items.mapNotNull { item -> byId[item.productId]?.let { line(item, it, rate) } }, rate)
        }
    }

    private fun line(item: CartItem, product: Product, rate: ExchangeRate): CartLine =
        if (product.isDiscontinued) {
            CartLine.Unavailable(item, product)
        } else {
            CartLine.Available(item, product, rate.toArs(product.price))
        }
}
