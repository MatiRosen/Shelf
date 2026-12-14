package com.rosenlabs.shelf.feature.catalog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchKeyTest {

    @Test
    fun `drops surrounding spaces, case and accents`() {
        assertEquals("cafe con leche", "  Café con LECHE ".toSearchKey())
    }

    @Test
    fun `keeps inner spaces and every other character`() {
        assertEquals("50% off_now", "50% Off_Now".toSearchKey())
    }

    @Test
    fun `the tilde of an ñ goes like any accent`() {
        assertEquals("nandu", "Ñandú".toSearchKey())
    }
}
