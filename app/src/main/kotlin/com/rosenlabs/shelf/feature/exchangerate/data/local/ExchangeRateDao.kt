package com.rosenlabs.shelf.feature.exchangerate.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeRateDao {

    @Query("SELECT * FROM exchange_rate WHERE id = ${ExchangeRateEntity.LATEST_ID}")
    fun observeLatest(): Flow<ExchangeRateEntity?>

    @Upsert
    suspend fun upsert(rate: ExchangeRateEntity)
}
