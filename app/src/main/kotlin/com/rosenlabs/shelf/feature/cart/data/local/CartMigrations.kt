package com.rosenlabs.shelf.feature.cart.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Version 4 adds the cart. It starts empty. */
@Suppress("MagicNumber") // The schema versions a migration goes between.
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cart_items` (`productId` INTEGER NOT NULL, `quantity` INTEGER NOT NULL, " +
                "`addedAt` INTEGER NOT NULL, PRIMARY KEY(`productId`))",
        )
    }
}
