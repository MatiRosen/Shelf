package com.rosenlabs.shelf.feature.catalog.presentation.list

import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

/** Ticks when the test sets [now]. */
class FakeMinuteTicker(start: Instant) : MinuteTicker {
    val now = MutableStateFlow(start)
    override fun ticks() = now
}
