package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.feature.exchangerate.domain.ExchangeRate

/**
 * The catalog as the screen shows it: the matching [products] priced in pesos, the [categories] of every cached
 * product, the [rate] used, and how many products are cached before filtering ([catalogSize]).
 */
data class CatalogContent(
    val products: List<PricedProduct>,
    val categories: List<String>,
    val rate: ExchangeRate,
    val catalogSize: Int,
)
