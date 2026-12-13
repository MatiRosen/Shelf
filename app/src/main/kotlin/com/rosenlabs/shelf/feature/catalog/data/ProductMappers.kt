package com.rosenlabs.shelf.feature.catalog.data

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.core.network.toExactDecimal
import com.rosenlabs.shelf.feature.catalog.domain.Product
import com.rosenlabs.shelf.feature.catalog.domain.Rating

/*
 * Mappers between the catalog's DTOs, entities and domain models.
 * Data Mapper pattern (Martin Fowler, Patterns of Enterprise Application Architecture), see docs/design-patterns.md.
 */

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    title = title,
    description = description,
    category = category,
    price = Money(priceUsd, Currency.USD),
    imageUrl = imageUrl,
    rating = Rating(rate = ratingRate, count = ratingCount),
)

fun ProductDto.toEntity(): ProductEntity = ProductEntity(
    id = id,
    title = title.trim(),
    description = description,
    category = category,
    priceUsd = price.toExactDecimal(),
    imageUrl = image,
    ratingRate = rating.rate,
    ratingCount = rating.count,
)
