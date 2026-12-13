package com.rosenlabs.shelf

import com.rosenlabs.shelf.core.network.di.NetworkModule
import com.rosenlabs.shelf.core.network.networkJson
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.core.testing.FixtureInterceptor
import com.rosenlabs.shelf.core.time.di.ClockModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Instant

/** App tests never reach the network: every API answers from the fixtures. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [NetworkModule::class])
object FixtureNetworkModule {

    @Provides
    @Singleton
    fun json(): Json = networkJson

    @Provides
    @Singleton
    fun okHttpClient(): OkHttpClient = OkHttpClient.Builder().addInterceptor(FixtureInterceptor).build()
}

/** App tests run at the time the fixtures were saved. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ClockModule::class])
object FixedClockModule {

    val NOW: Instant = Instant.parse("2026-12-13T06:00:00Z")

    @Provides
    fun clock(): Clock = FakeClock(NOW)
}
