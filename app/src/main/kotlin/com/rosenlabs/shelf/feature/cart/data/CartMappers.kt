package com.rosenlabs.shelf.feature.cart.data

import com.rosenlabs.shelf.feature.cart.data.local.CartItemEntity
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem

/*
 * Mappers between the cart's entity and its domain model.
 * Data Mapper pattern (Martin Fowler, Patterns of Enterprise Application Architecture), see docs/design-patterns.md.
 */

fun CartItemEntity.toDomain(): CartItem = CartItem(productId = productId, quantity = quantity, addedAt = addedAt)

fun CartItem.toEntity(): CartItemEntity = CartItemEntity(productId = productId, quantity = quantity, addedAt = addedAt)
