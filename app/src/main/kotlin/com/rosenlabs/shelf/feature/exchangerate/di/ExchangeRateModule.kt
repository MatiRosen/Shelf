package com.rosenlabs.shelf.feature.exchangerate.di

import com.rosenlabs.shelf.core.network.buildRetrofit
import com.rosenlabs.shelf.feature.exchangerate.data.OfflineFirstExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.data.local.BundledReferenceRateProvider
import com.rosenlabs.shelf.feature.exchangerate.data.local.ExchangeRateDao
import com.rosenlabs.shelf.feature.exchangerate.data.local.ExchangeRateDatabase
import com.rosenlabs.shelf.feature.exchangerate.data.remote.ComparaDolarApi
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ReferenceRateProvider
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
abstract class ExchangeRateModule {

    @Binds
    abstract fun exchangeRateRepository(repository: OfflineFirstExchangeRateRepository): ExchangeRateRepository

    @Binds
    abstract fun referenceRateProvider(provider: BundledReferenceRateProvider): ReferenceRateProvider

    companion object {
        private const val BASE_URL = "https://api.comparadolar.ar/"

        /** Takes the client lazily: building the API must not build it (see [buildRetrofit]). */
        @Provides
        @Singleton
        fun comparaDolarApi(client: Lazy<OkHttpClient>, json: Json): ComparaDolarApi =
            buildRetrofit(BASE_URL, client::get, json).create()

        @Provides
        fun exchangeRateDao(database: ExchangeRateDatabase): ExchangeRateDao = database.exchangeRateDao()
    }
}
