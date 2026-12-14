package com.rosenlabs.shelf

import android.content.Context
import androidx.room.Room
import com.rosenlabs.shelf.feature.catalog.data.CatalogDatabase
import com.rosenlabs.shelf.feature.catalog.data.MIGRATION_1_2
import com.rosenlabs.shelf.feature.exchangerate.data.ExchangeRateDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the app's Room database and binds each feature's view of it. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    @Binds
    abstract fun catalogDatabase(database: ShelfDatabase): CatalogDatabase

    @Binds
    abstract fun exchangeRateDatabase(database: ShelfDatabase): ExchangeRateDatabase

    companion object {

        private const val DATABASE_NAME = "shelf.db"

        @Provides
        @Singleton
        fun database(@ApplicationContext context: Context): ShelfDatabase =
            Room.databaseBuilder(context, ShelfDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
