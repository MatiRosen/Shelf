package com.rosenlabs.shelf.core.time.di

import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.time.Clock

class ClockModuleTest {

    @Test
    fun `the app reads the system clock`() {
        assertSame(Clock.System, ClockModule.clock())
    }
}
