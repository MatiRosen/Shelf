package com.rosenlabs.shelf.feature.catalog.data.local

import com.rosenlabs.shelf.feature.catalog.data.toCents
import com.rosenlabs.shelf.feature.catalog.domain.model.toSearchKey
import java.math.BigDecimal

/** A cached product for the DAO tests, with its search key and its price in cents derived as the app derives them. */
fun productEntity(
    id: Int,
    title: String = "Product $id",
    price: String = "109.95",
    category: String = "electronics",
    discontinued: Boolean = false,
) = ProductEntity(
    id = id,
    title = title,
    description = "Description",
    category = category,
    priceUsd = BigDecimal(price),
    priceUsdCents = BigDecimal(price).toCents(),
    searchTitle = title.toSearchKey(),
    imageUrl = "https://fakestoreapi.com/img/$id.png",
    ratingRate = 3.9,
    ratingCount = 120,
    discontinued = discontinued,
)
