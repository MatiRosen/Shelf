package com.rosenlabs.shelf.feature.catalog.presentation.list

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The time now, and again every minute, so "5 minutes ago" stays true while the screen is open. */
fun interface MinuteTicker {
    fun ticks(): Flow<Instant>
}

class ClockMinuteTicker @Inject constructor(private val clock: Clock) : MinuteTicker {

    override fun ticks(): Flow<Instant> = flow {
        while (true) {
            emit(clock.now())
            delay(1.minutes)
        }
    }
}
