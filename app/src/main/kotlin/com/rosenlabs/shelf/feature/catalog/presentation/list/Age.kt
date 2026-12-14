package com.rosenlabs.shelf.feature.catalog.presentation.list

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** How long ago something happened, in its largest whole unit. */
sealed interface Age {
    data class Minutes(val value: Int) : Age
    data class Hours(val value: Int) : Age
    data class Days(val value: Int) : Age
}

/** Minutes under an hour, hours under a day, then days. A [then] after [now] (a clock change) counts as now. */
fun ageBetween(then: Instant, now: Instant): Age {
    val elapsed = (now - then).coerceAtLeast(Duration.ZERO)
    return when {
        elapsed < 1.hours -> Age.Minutes(elapsed.inWholeMinutes.toInt())
        elapsed < 1.days -> Age.Hours(elapsed.inWholeHours.toInt())
        else -> Age.Days(elapsed.inWholeDays.toInt())
    }
}
