package com.rosenlabs.shelf.core.time.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlin.time.Clock

/** The clock classes read the time from, so tests can replace it. */
@Module
@InstallIn(SingletonComponent::class)
object ClockModule {

    @Provides
    fun clock(): Clock = Clock.System
}
