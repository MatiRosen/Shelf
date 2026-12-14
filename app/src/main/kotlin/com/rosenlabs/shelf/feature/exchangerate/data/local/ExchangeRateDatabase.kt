package com.rosenlabs.shelf.feature.exchangerate.data.local

/** The part of the app's Room database the exchange rate uses. `ShelfDatabase`, in the app shell, implements it. */
interface ExchangeRateDatabase {
    fun exchangeRateDao(): ExchangeRateDao
}
