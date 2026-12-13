package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.feature.exchangerate.domain.RefreshExchangeRateUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/** Refreshes the products and the exchange rate at the same time. */
class RefreshCatalogUseCase @Inject constructor(
    private val products: ProductRepository,
    private val refreshExchangeRate: RefreshExchangeRateUseCase,
) {
    suspend operator fun invoke(): CatalogRefresh = coroutineScope {
        val productsResult = async { products.refresh() }
        val rateResult = async { refreshExchangeRate() }
        CatalogRefresh(products = productsResult.await(), rate = rateResult.await())
    }
}
