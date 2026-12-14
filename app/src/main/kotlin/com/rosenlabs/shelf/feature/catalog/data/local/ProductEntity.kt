package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal

/**
 * A cached FakeStore product. The price is in dollars, stored as exact text. [priceUsdCents] and [searchTitle] are
 * derived from the price and the title so SQLite can sort and search: it can neither order exact decimal text nor
 * remove accents.
 */
@Entity(tableName = ProductEntity.TABLE, indices = [Index("category")])
data class ProductEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val priceUsd: BigDecimal,
    /** [priceUsd] in cents, rounded half up. Only to sort: prices are read from [priceUsd]. */
    val priceUsdCents: Long,
    /** [title]'s search key (`toSearchKey`), to search and to sort by title. */
    val searchTitle: String,
    val imageUrl: String,
    val ratingRate: Double,
    val ratingCount: Int,
    /** FakeStore stopped returning it in a refresh. The catalog hides it; a cart line keeps it. */
    @ColumnInfo(defaultValue = "0") val discontinued: Boolean = false,
) {
    companion object {
        const val TABLE = "products"
    }
}
