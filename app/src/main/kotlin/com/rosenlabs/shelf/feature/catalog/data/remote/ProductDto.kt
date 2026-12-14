package com.rosenlabs.shelf.feature.catalog.data.remote

import kotlinx.serialization.Serializable

/** One product of `GET /products`. The price is in US dollars. */
@Serializable
data class ProductDto(
    val id: Int,
    val title: String,
    val price: Double,
    val description: String = "",
    val category: String,
    val image: String,
    val rating: RatingDto = RatingDto(),
)

@Serializable
data class RatingDto(val rate: Double = 0.0, val count: Int = 0)
