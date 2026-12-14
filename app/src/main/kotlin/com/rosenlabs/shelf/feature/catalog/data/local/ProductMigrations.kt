package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rosenlabs.shelf.feature.catalog.data.toCents
import com.rosenlabs.shelf.feature.catalog.domain.model.toSearchKey
import java.math.BigDecimal

/**
 * Version 2 adds two columns derived from each cached product: `priceUsdCents` and `searchTitle`. SQLite can compute
 * neither (exact decimals, accents): this copies the table in SQL and fills those two in Kotlin, so the cache survives
 * the update. Room runs it on its own thread, inside a transaction, when the database is first opened.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE `products_v2` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, `priceUsd` TEXT NOT NULL, `priceUsdCents` INTEGER NOT NULL, " +
                "`searchTitle` TEXT NOT NULL, `imageUrl` TEXT NOT NULL, `ratingRate` REAL NOT NULL, " +
                "`ratingCount` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "INSERT INTO products_v2 (id, title, description, category, priceUsd, priceUsdCents, searchTitle, " +
                "imageUrl, ratingRate, ratingCount) SELECT id, title, description, category, priceUsd, 0, '', " +
                "imageUrl, ratingRate, ratingCount FROM products",
        )
        db.query("SELECT id, title, priceUsd FROM products").use { rows ->
            while (rows.moveToNext()) {
                val cents = BigDecimal(rows.getString(2)).toCents()
                val searchTitle = rows.getString(1).toSearchKey()
                db.execSQL(
                    "UPDATE products_v2 SET priceUsdCents = ?, searchTitle = ? WHERE id = ?",
                    arrayOf<Any>(cents, searchTitle, rows.getInt(0)),
                )
            }
        }
        db.execSQL("DROP TABLE products")
        db.execSQL("ALTER TABLE products_v2 RENAME TO products")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_products_category` ON `products` (`category`)")
    }
}

/**
 * Version 3 adds `discontinued`: a refresh marks the products FakeStore stops returning instead of deleting them, so a
 * cart can still name them. Every product cached before the update is on sale.
 */
@Suppress("MagicNumber") // The schema versions a migration goes between.
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `products` ADD COLUMN `discontinued` INTEGER NOT NULL DEFAULT 0")
    }
}
