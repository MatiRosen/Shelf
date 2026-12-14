package com.rosenlabs.shelf.feature.catalog.di

import com.rosenlabs.shelf.core.network.buildRetrofit
import com.rosenlabs.shelf.feature.catalog.data.OfflineFirstProductRepository
import com.rosenlabs.shelf.feature.catalog.data.remote.FakeStoreApi
import com.rosenlabs.shelf.feature.catalog.domain.repository.ProductRepository
import com.rosenlabs.shelf.feature.catalog.presentation.list.ClockMinuteTicker
import com.rosenlabs.shelf.feature.catalog.presentation.list.MinuteTicker
import dagger.Binds
import dagger.Lazy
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

        /** Takes the client lazily: building the API must not build it (see [buildRetrofit]). */
        @Provides
        @Singleton
        fun fakeStoreApi(client: Lazy<OkHttpClient>, json: Json): FakeStoreApi =
            buildRetrofit(BASE_URL, client::get, json).create()
    }
}
