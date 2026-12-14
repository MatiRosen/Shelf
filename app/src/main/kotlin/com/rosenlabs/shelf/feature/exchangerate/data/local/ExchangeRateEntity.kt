package com.rosenlabs.shelf.feature.exchangerate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal
import kotlin.time.Instant

/** The one live rate the app keeps: the last one it picked, so prices still show offline. */
@Entity(tableName = "exchange_rate")
data class ExchangeRateEntity(
    @PrimaryKey val id: Int = LATEST_ID,
    val arsPerUsd: BigDecimal,
    val provider: String,
    val fetchedAt: Instant,
) {
    companion object {
        const val LATEST_ID = 0
    }
}
