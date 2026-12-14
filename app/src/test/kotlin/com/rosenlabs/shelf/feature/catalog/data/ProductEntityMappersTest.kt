package com.rosenlabs.shelf.feature.catalog.data

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.feature.catalog.data.local.ProductEntity
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.catalog.domain.model.Rating
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ProductEntityMappersTest {

    @Test
    fun `an entity becomes a product priced in dollars`() {
        val entity = ProductEntity(
            id = 1,
            title = "Backpack",
            description = "A bag",
            category = "men's clothing",
            priceUsd = BigDecimal("109.95"),
            priceUsdCents = 10995,
            searchTitle = "backpack",
            imageUrl = "https://fakestoreapi.com/img/1.png",
            ratingRate = 3.9,
            ratingCount = 120,
        )

        assertEquals(
            Product(
                id = 1,
                title = "Backpack",
                description = "A bag",
                category = "men's clothing",
                price = Money(BigDecimal("109.95"), Currency.USD),
                imageUrl = "https://fakestoreapi.com/img/1.png",
                rating = Rating(rate = 3.9, count = 120),
            ),
            entity.toDomain(),
        )
    }
}
