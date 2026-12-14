package com.rosenlabs.shelf.feature.catalog.domain.model

import com.rosenlabs.shelf.core.domain.Money

/** A product with its [price] in pesos, converted with the rate in use. */
data class PricedProduct(val product: Product, val price: Money)
