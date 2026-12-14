package com.rosenlabs.shelf.feature.catalog.data.local

import androidx.room.InvalidationTracker

/** The part of the app's Room database the catalog uses. `ShelfDatabase`, in the app shell, implements it. */
interface CatalogDatabase {

    /** Tells which tables changed. */
    val invalidationTracker: InvalidationTracker

    fun productDao(): ProductDao

    fun productSearchDao(): ProductSearchDao
}
