package com.rosenlabs.shelf

import androidx.room.Database
import androidx.room.InvalidationTracker
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.rosenlabs.shelf.core.database.DatabaseConverters
import com.rosenlabs.shelf.feature.cart.data.local.CartDao
import com.rosenlabs.shelf.feature.cart.data.local.CartDatabase
import com.rosenlabs.shelf.feature.cart.data.local.CartItemEntity
import com.rosenlabs.shelf.feature.cart.data.local.MIGRATION_3_4
import com.rosenlabs.shelf.feature.catalog.data.local.CatalogDatabase
import com.rosenlabs.shelf.feature.catalog.data.local.MIGRATION_1_2
import com.rosenlabs.shelf.feature.catalog.data.local.MIGRATION_2_3
import com.rosenlabs.shelf.feature.catalog.data.local.ProductDao
import com.rosenlabs.shelf.feature.catalog.data.local.ProductEntity
import com.rosenlabs.shelf.feature.catalog.data.local.ProductSearchDao
import com.rosenlabs.shelf.feature.exchangerate.data.local.ExchangeRateDao
import com.rosenlabs.shelf.feature.exchangerate.data.local.ExchangeRateDatabase
import com.rosenlabs.shelf.feature.exchangerate.data.local.ExchangeRateEntity

/**
 * The app's one Room database. It lives in the app shell because it lists every feature's entities, and `core` must
 * not import features. Each feature sees only its own interface (see the database decision in the Brain).
 */
@Database(
    entities = [ProductEntity::class, ExchangeRateEntity::class, CartItemEntity::class],
    version = 4,
    exportSchema = true,
)
@TypeConverters(DatabaseConverters::class)
abstract class ShelfDatabase : RoomDatabase(), CatalogDatabase, ExchangeRateDatabase, CartDatabase {

    // RoomDatabase already has it. Without this override Room's processor sees an abstract member of the database,
    // which it reads as one more DAO.
    override val invalidationTracker: InvalidationTracker
        get() = super.invalidationTracker

    abstract override fun productDao(): ProductDao
    abstract override fun productSearchDao(): ProductSearchDao
    abstract override fun exchangeRateDao(): ExchangeRateDao
    abstract override fun cartDao(): CartDao
}

/** Adds every migration, oldest first. The app's builder and the migration tests share this one list. */
fun RoomDatabase.Builder<ShelfDatabase>.addShelfMigrations(): RoomDatabase.Builder<ShelfDatabase> =
    addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
