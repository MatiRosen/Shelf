package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.feature.exchangerate.domain.ObserveExchangeRateUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.toArs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** The cached products that match a query, priced in pesos with the rate in use, updated on every change. */
class ObserveCatalogUseCase @Inject constructor(
    private val products: ProductRepository,
    private val observeExchangeRate: ObserveExchangeRateUseCase,
) {
    operator fun invoke(query: CatalogQuery): Flow<CatalogContent> =
        combine(products.observeProducts(), observeExchangeRate()) { all, rate ->
            CatalogContent(
                products = all.matching(query).map { PricedProduct(it, rate.toArs(it.price)) },
                categories = all.categories(),
                rate = rate,
                catalogSize = all.size,
            )
        }
}
