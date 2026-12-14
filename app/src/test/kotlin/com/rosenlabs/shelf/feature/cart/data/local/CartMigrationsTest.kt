package com.rosenlabs.shelf.feature.cart.data.local

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.MigrationTestDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Opens a version 3 database the way the app does, so Room runs the cart's migration and checks the result. */
@RunWith(AndroidJUnit4::class)
class CartMigrationsTest {

    private val databases = MigrationTestDatabase(ApplicationProvider.getApplicationContext())

    @After
    fun tearDown() {
        databases.delete()
    }

    @Test
    fun `version 4 adds an empty cart and keeps the products`() {
        databases.create(
            3,
            "INSERT INTO products (id, title, description, category, priceUsd, priceUsdCents, searchTitle, imageUrl, " +
                "ratingRate, ratingCount, discontinued) VALUES (1, 'Backpack', 'Description', 'electronics', " +
                "'109.95', 10995, 'backpack', 'https://fakestoreapi.com/img/1.png', 3.9, 120, 0)",
        )

        assertEquals(
            listOf("Backpack", "0"),
            databases.queryMigrated("SELECT title, (SELECT COUNT(*) FROM cart_items) FROM products"),
        )
    }
}
