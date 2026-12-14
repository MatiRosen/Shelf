package com.rosenlabs.shelf.core.testing

import kotlin.time.Clock
import kotlin.time.Instant

/** A clock that says whatever time the test sets. */
class FakeClock(var now: Instant) : Clock {
    override fun now(): Instant = now
}
