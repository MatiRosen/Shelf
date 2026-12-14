package com.rosenlabs.shelf.feature.catalog.presentation.list

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ClockMinuteTickerTest {

    @Test
    fun `emits the time at once and then every minute`() = runTest {
        val start = Instant.parse("2026-12-13T06:00:00Z")
        val clock = object : Clock {
            override fun now(): Instant = start + testScheduler.currentTime.milliseconds
        }

        val ticks = ClockMinuteTicker(clock).ticks().take(3).toList()

        assertEquals(listOf(start, start + 1.minutes, start + 2.minutes), ticks)
    }
}
