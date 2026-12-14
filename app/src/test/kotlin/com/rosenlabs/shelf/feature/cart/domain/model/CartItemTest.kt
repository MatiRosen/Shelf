package com.rosenlabs.shelf.feature.cart.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Instant

class CartItemTest {

    private val now = Instant.parse("2026-12-13T12:00:00Z")

    @Test
    fun `plus one adds a unit up to 99`() {
        assertEquals(2, CartItem(1, 1, now).plusOne().quantity)
        assertEquals(99, CartItem(1, 99, now).plusOne().quantity)
        assertFalse(CartItem(1, 99, now).canAddOne)
    }

    @Test
    fun `minus one takes a unit, and the last one takes the product out`() {
        assertEquals(1, CartItem(1, 2, now).minusOne()?.quantity)
        assertNull(CartItem(1, 1, now).minusOne())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `an item has at least one unit`() {
        CartItem(1, 0, now)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `an item has at most 99 units`() {
        CartItem(1, 100, now)
    }
}
