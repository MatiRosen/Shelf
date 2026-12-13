package com.rosenlabs.shelf

import android.content.Context
import androidx.room.Room
import com.rosenlabs.shelf.feature.catalog.data.CatalogDatabase
import com.rosenlabs.shelf.feature.exchangerate.data.ExchangeRateDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the app's Room database and each feature's view of it. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "shelf.db"

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ShelfDatabase =
        Room.databaseBuilder(context, ShelfDatabase::class.java, DATABASE_NAME).build()

    @Provides
    fun catalogDatabase(database: ShelfDatabase): CatalogDatabase = database

    @Provides
    fun exchangeRateDatabase(database: ShelfDatabase): ExchangeRateDatabase = database
}
