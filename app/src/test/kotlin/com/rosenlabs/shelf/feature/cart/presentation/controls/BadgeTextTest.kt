package com.rosenlabs.shelf.feature.cart.presentation.controls

import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeTextTest {

    @Test
    fun `shows the count up to 99, then the overflow text`() {
        assertEquals("3", badgeText(3, overflow = "99+"))
        assertEquals("99", badgeText(99, overflow = "99+"))
        assertEquals("99+", badgeText(100, overflow = "99+"))
    }
}
