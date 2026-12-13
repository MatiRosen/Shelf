package com.rosenlabs.shelf.feature.catalog.data

import com.rosenlabs.shelf.core.network.networkJson
import com.rosenlabs.shelf.core.testing.Fixtures
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ProductDtoMappersTest {

    @Test
    fun `every FakeStore price keeps the decimal it was written with`() {
        val json = Fixtures.read("/fakestore/products.json")
        val written = networkJson.parseToJsonElement(json).jsonArray
            .map { BigDecimal(it.jsonObject.getValue("price").jsonPrimitive.content) }

        val stored = networkJson.decodeFromString<List<ProductDto>>(json).map { it.toEntity().priceUsd }

        assertEquals(20, stored.size)
        assertEquals(written, stored)
    }

    @Test
    fun `a product becomes an entity`() {
        val dto = ProductDto(
            id = 1,
            title = "Backpack",
            price = 109.95,
            description = "A bag",
            category = "men's clothing",
            image = "https://fakestoreapi.com/img/1.png",
            rating = RatingDto(rate = 3.9, count = 120),
        )

        assertEquals(
            ProductEntity(
                1,
                "Backpack",
                "A bag",
                "men's clothing",
                BigDecimal("109.95"),
                "https://fakestoreapi.com/img/1.png",
                3.9,
                120,
            ),
            dto.toEntity(),
        )
    }

    @Test
    fun `titles lose the spaces FakeStore leaves around them`() {
        val dto = ProductDto(
            id = 2,
            title = "Mens Casual Premium Slim Fit T-Shirts ",
            price = 22.3,
            category = "men's clothing",
            image = "https://x/2.png",
        )

        assertEquals("Mens Casual Premium Slim Fit T-Shirts", dto.toEntity().title)
    }

    @Test
    fun `a product without a rating has no stars`() {
        val dto = ProductDto(
            id = 1,
            title = "Backpack",
            price = 10.0,
            category = "electronics",
            image = "https://x/1.png",
        )

        assertEquals(0.0, dto.toEntity().ratingRate, 0.0)
        assertEquals(0, dto.toEntity().ratingCount)
    }
}
