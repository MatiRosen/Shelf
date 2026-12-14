package com.rosenlabs.shelf.feature.catalog.domain.model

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
    /** FakeStore no longer returns it. The catalog hides it; a cart keeps it, marked as no longer available. */
    val isDiscontinued: Boolean = false,
)

/** The average rating out of 5, and how many people rated. */
data class Rating(val rate: Double, val count: Int)
