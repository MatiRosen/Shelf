package com.rosenlabs.shelf.feature.cart.data

import com.rosenlabs.shelf.feature.cart.data.local.CartItemEntity
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class CartMappersTest {

    private val addedAt = Instant.parse("2026-12-13T10:00:00Z")

    @Test
    fun `an entity becomes the item it stores, and back`() {
        val entity = CartItemEntity(productId = 7, quantity = 3, addedAt = addedAt)
        val item = CartItem(productId = 7, quantity = 3, addedAt = addedAt)

        assertEquals(item, entity.toDomain())
        assertEquals(entity, item.toEntity())
    }
}
