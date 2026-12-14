package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.core.domain.Money

/** A product of the catalog, priced in dollars as FakeStore sells it. [category] is FakeStore's slug. */
data class Product(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val price: Money,
    val imageUrl: String,
    val rating: Rating,
)

/** The average rating out of 5, and how many people rated. */
data class Rating(val rate: Double, val count: Int)
