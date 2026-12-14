package com.rosenlabs.shelf.feature.cart.data.local

/** The part of the app's Room database the cart uses. `ShelfDatabase`, in the app shell, implements it. */
interface CartDatabase {
    fun cartDao(): CartDao
}
