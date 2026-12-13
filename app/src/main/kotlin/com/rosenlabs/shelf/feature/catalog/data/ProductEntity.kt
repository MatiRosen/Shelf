package com.rosenlabs.shelf.feature.catalog.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

/** A cached FakeStore product. The price is in dollars, stored as exact text. */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val priceUsd: BigDecimal,
    val imageUrl: String,
    val ratingRate: Double,
    val ratingCount: Int,
)
