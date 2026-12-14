package com.rosenlabs.shelf.feature.catalog.presentation.list

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class AgeTest {

    private val then = Instant.parse("2026-12-13T06:00:00Z")

    private fun ageAfter(elapsed: Duration) = ageBetween(then, then + elapsed)

    @Test
    fun `under an hour counts minutes`() {
        assertEquals(Age.Minutes(0), ageAfter(59.seconds))
        assertEquals(Age.Minutes(59), ageAfter(59.minutes + 59.seconds))
    }

    @Test
    fun `under a day counts hours`() {
        assertEquals(Age.Hours(1), ageAfter(1.hours))
        assertEquals(Age.Hours(23), ageAfter(23.hours + 59.minutes))
    }

    @Test
    fun `then it counts days`() {
        assertEquals(Age.Days(1), ageAfter(1.days))
        assertEquals(Age.Days(40), ageAfter(40.days + 5.hours))
    }

    @Test
    fun `a time in the future, after a clock change, is now`() {
        assertEquals(Age.Minutes(0), ageAfter((-5).minutes))
    }
}
