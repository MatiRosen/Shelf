package com.rosenlabs.shelf.feature.catalog.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.ShelfDatabase
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Opens a version 1 database the way the app does, so Room runs [MIGRATION_1_2] and then checks the result against
 * version 2's schema: a table that does not match fails with "Migration didn't properly handle".
 *
 * Room's `MigrationTestHelper` would read the exported schemas from the test's assets, but Robolectric only sees the
 * app's own assets, and the schemas do not belong in the APK. So the version 1 database is built here from the
 * exported `1.json`.
 */
@RunWith(AndroidJUnit4::class)
class ProductMigrationsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        context.deleteDatabase(DATABASE)
    }

    @Test
    fun `version 2 keeps the cached products and derives their search key and price in cents`() {
        createVersion1(
            "INSERT INTO products (id, title, description, category, priceUsd, imageUrl, ratingRate, ratingCount) " +
                "VALUES (1, 'Café Backpack', 'Description', 'men''s clothing', '109.95', " +
                "'https://fakestoreapi.com/img/1.png', 3.9, 120)",
        )

        val row = queryMigrated("SELECT title, searchTitle, priceUsd, priceUsdCents, category FROM products")

        assertEquals(listOf("Café Backpack", "cafe backpack", "109.95", "10995", "men's clothing"), row)
    }

    @Test
    fun `version 2 keeps the exchange rate`() {
        createVersion1("INSERT INTO exchange_rate (id, arsPerUsd, provider, fetchedAt) VALUES (0, '1641', 'Balanz', 1)")

        assertEquals(listOf("1641", "Balanz"), queryMigrated("SELECT arsPerUsd, provider FROM exchange_rate"))
    }

    /** A version 1 database built from its exported schema, holding the rows [inserts] add. */
    private fun createVersion1(vararg inserts: String) {
        val schema = JSONObject(File(SCHEMAS, "1.json").readText()).getJSONObject("database")
        val entities = schema.getJSONArray("entities")
        context.openOrCreateDatabase(DATABASE, Context.MODE_PRIVATE, null).use { db ->
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                db.execSQL(entity.getString("createSql").replace(TABLE_NAME, entity.getString("tableName")))
            }
            inserts.forEach(db::execSQL)
            db.version = 1
        }
    }

    /** The first row of [sql], read after the app's database builder migrated the database. */
    private fun queryMigrated(sql: String): List<String> {
        val database = Room.databaseBuilder(context, ShelfDatabase::class.java, DATABASE)
            .addMigrations(MIGRATION_1_2)
            .build()
        try {
            database.openHelper.writableDatabase.query(sql).use { cursor ->
                assertTrue(cursor.moveToFirst())
                return (0 until cursor.columnCount).map { cursor.getString(it) }
            }
        } finally {
            database.close()
        }
    }

    private companion object {
        const val DATABASE = "migration-test.db"
        const val SCHEMAS = "schemas/com.rosenlabs.shelf.ShelfDatabase"
        const val TABLE_NAME = "\${TABLE_NAME}"
    }
}
