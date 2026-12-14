package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.MigrationTestDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Opens old databases the way the app does, so Room runs the catalog's migrations and checks the result. */
@RunWith(AndroidJUnit4::class)
class ProductMigrationsTest {

    private val databases = MigrationTestDatabase(ApplicationProvider.getApplicationContext())

    @After
    fun tearDown() {
        databases.delete()
    }

    @Test
    fun `version 2 keeps the cached products and derives their search key and price in cents`() {
        databases.create(
            1,
            "INSERT INTO products (id, title, description, category, priceUsd, imageUrl, ratingRate, ratingCount) " +
                "VALUES (1, 'Café Backpack', 'Description', 'men''s clothing', '109.95', " +
                "'https://fakestoreapi.com/img/1.png', 3.9, 120)",
        )

        val row = databases.queryMigrated("SELECT title, searchTitle, priceUsd, priceUsdCents, category FROM products")

        assertEquals(listOf("Café Backpack", "cafe backpack", "109.95", "10995", "men's clothing"), row)
    }

    @Test
    fun `version 2 keeps the exchange rate`() {
        databases.create(
            1,
            "INSERT INTO exchange_rate (id, arsPerUsd, provider, fetchedAt) VALUES (0, '1641', 'Balanz', 1)",
        )

        assertEquals(listOf("1641", "Balanz"), databases.queryMigrated("SELECT arsPerUsd, provider FROM exchange_rate"))
    }

    @Test
    fun `version 3 keeps every cached product on sale`() {
        databases.create(
            2,
            "INSERT INTO products (id, title, description, category, priceUsd, priceUsdCents, searchTitle, imageUrl, " +
                "ratingRate, ratingCount) VALUES (1, 'Backpack', 'Description', 'electronics', '109.95', 10995, " +
                "'backpack', 'https://fakestoreapi.com/img/1.png', 3.9, 120)",
        )

        assertEquals(listOf("Backpack", "0"), databases.queryMigrated("SELECT title, discontinued FROM products"))
    }
}
