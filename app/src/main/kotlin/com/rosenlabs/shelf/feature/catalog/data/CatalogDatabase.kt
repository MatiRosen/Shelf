package com.rosenlabs.shelf.feature.catalog.data

/** The part of the app's Room database the catalog uses. `ShelfDatabase`, in the app shell, implements it. */
interface CatalogDatabase {
    fun productDao(): ProductDao
    fun productSearchDao(): ProductSearchDao
}
