package com.rosenlabs.shelf.feature.catalog.data

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.core.network.toExactDecimal
import com.rosenlabs.shelf.feature.catalog.data.local.ProductEntity
import com.rosenlabs.shelf.feature.catalog.data.remote.ProductDto
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.catalog.domain.model.Rating
import com.rosenlabs.shelf.feature.catalog.domain.model.toSearchKey
import java.math.BigDecimal
import java.math.RoundingMode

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
    isDiscontinued = discontinued,
)

fun ProductDto.toEntity(): ProductEntity {
    val title = title.trim()
    val priceUsd = price.toExactDecimal()
    return ProductEntity(
        id = id,
        title = title,
        description = description,
        category = category,
        priceUsd = priceUsd,
        priceUsdCents = priceUsd.toCents(),
        searchTitle = title.toSearchKey(),
        imageUrl = image,
        ratingRate = rating.rate,
        ratingCount = rating.count,
    )
}

/** This dollar amount in cents, rounded half up: the sort key of a price. */
internal fun BigDecimal.toCents(): Long = movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
