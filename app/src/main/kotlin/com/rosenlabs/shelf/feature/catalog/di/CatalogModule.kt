package com.rosenlabs.shelf.feature.catalog.di

import com.rosenlabs.shelf.core.network.buildRetrofit
import com.rosenlabs.shelf.feature.catalog.data.CatalogDatabase
import com.rosenlabs.shelf.feature.catalog.data.FakeStoreApi
import com.rosenlabs.shelf.feature.catalog.data.OfflineFirstProductRepository
import com.rosenlabs.shelf.feature.catalog.data.ProductDao
import com.rosenlabs.shelf.feature.catalog.data.ProductSearchDao
import com.rosenlabs.shelf.feature.catalog.domain.ProductRepository
import com.rosenlabs.shelf.feature.catalog.presentation.ClockMinuteTicker
import com.rosenlabs.shelf.feature.catalog.presentation.MinuteTicker
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import retrofit2.create
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogModule {

    @Binds
    abstract fun productRepository(repository: OfflineFirstProductRepository): ProductRepository

    @Binds
    abstract fun minuteTicker(ticker: ClockMinuteTicker): MinuteTicker

    companion object {
        private const val BASE_URL = "https://fakestoreapi.com/"

        @Provides
        @Singleton
        fun fakeStoreApi(client: OkHttpClient, json: Json): FakeStoreApi =
            buildRetrofit(BASE_URL, client, json).create()

        @Provides
        fun productDao(database: CatalogDatabase): ProductDao = database.productDao()

        @Provides
        fun productSearchDao(database: CatalogDatabase): ProductSearchDao = database.productSearchDao()
    }
}
