package com.rosenlabs.shelf.feature.cart.domain.usecase

import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.model.CartLine
import com.rosenlabs.shelf.feature.cart.domain.model.PricedCart
import com.rosenlabs.shelf.feature.cart.domain.repository.CartRepository
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.catalog.domain.repository.ProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.model.toArs
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.ObserveExchangeRateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The cart priced in pesos: its items, their products from the catalog and the rate in use. It follows all three, so
 * a refresh of the catalog or of the rate shows in the cart at once.
 *
 * It reads the cart and the rate once, and follows the products again only when other products enter or leave the
 * cart: a change of quantity reuses them. Each set of products only matches the items it was asked for, so a product
 * just added never shows without its price.
 */
class ObserveCartUseCase @Inject constructor(
    private val cart: CartRepository,
    private val products: ProductRepository,
    private val observeExchangeRate: ObserveExchangeRateUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<PricedCart> = channelFlow {
        val items = cart.observeItems().stateIn(this)
        val itemsWithProducts = items.map { it.productIds() }
            .distinctUntilChanged()
            .flatMapLatest { ids ->
                combine(items.filter { it.productIds() == ids }, products.observeProducts(ids)) { current, found ->
                    current.withProducts(found)
                }
            }
        combine(itemsWithProducts, observeExchangeRate()) { lines, rate ->
            PricedCart(lines.map { (item, product) -> line(item, product, rate) }, rate)
        }.collect { send(it) }
    }

    private fun line(item: CartItem, product: Product, rate: ExchangeRate): CartLine =
        if (product.isDiscontinued) {
            CartLine.Unavailable(item, product)
        } else {
            CartLine.Available(item, product, rate.toArs(product.price))
        }
}

private fun List<CartItem>.productIds(): Set<Int> = mapTo(HashSet()) { it.productId }

private fun List<CartItem>.withProducts(found: List<Product>): List<Pair<CartItem, Product>> {
    val byId = found.associateBy { it.id }
    // Since schema 3 the catalog never deletes a product, so every item finds its product.
    return mapNotNull { item -> byId[item.productId]?.let { item to it } }
}
