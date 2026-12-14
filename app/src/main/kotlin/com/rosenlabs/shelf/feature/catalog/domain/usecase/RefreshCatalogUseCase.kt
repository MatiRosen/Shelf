package com.rosenlabs.shelf.feature.catalog.domain.usecase

import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogRefresh
import com.rosenlabs.shelf.feature.catalog.domain.repository.ProductRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.RefreshExchangeRateUseCase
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
