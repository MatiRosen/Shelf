package com.rosenlabs.shelf

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.rosenlabs.shelf.core.database.DatabaseConverters
import com.rosenlabs.shelf.feature.exchangerate.data.ExchangeRateDao
import com.rosenlabs.shelf.feature.exchangerate.data.ExchangeRateDatabase
import com.rosenlabs.shelf.feature.exchangerate.data.ExchangeRateEntity

/**
 * The app's one Room database. It lives in the app shell because it lists every feature's entities, and `core` must
 * not import features. Each feature sees only its own interface (see the database decision in the Brain).
 */
@Database(entities = [ExchangeRateEntity::class], version = 1, exportSchema = true)
@TypeConverters(DatabaseConverters::class)
abstract class ShelfDatabase : RoomDatabase(), ExchangeRateDatabase {
    abstract override fun exchangeRateDao(): ExchangeRateDao
}
