package com.rosenlabs.shelf.feature.catalog.domain.model

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import java.math.BigDecimal

/** A product priced in dollars. Override what a test is about. */
@Suppress("LongParameterList") // A test builder: each field of Product can be set by name.
fun product(
    id: Int,
    title: String = "Product $id",
    category: String = "electronics",
    price: String = "10",
    description: String = "Description of product $id",
    discontinued: Boolean = false,
) = Product(
    id = id,
    title = title,
    description = description,
    category = category,
    price = Money(BigDecimal(price), Currency.USD),
    imageUrl = "https://fakestoreapi.com/img/$id.png",
    rating = Rating(rate = 3.9, count = 120),
    isDiscontinued = discontinued,
)
