package com.rosenlabs.shelf.feature.exchangerate.data.remote

import retrofit2.http.GET

/** comparadolar.ar's public API: one dollar quote per provider. */
interface ComparaDolarApi {

    @GET("usd")
    suspend fun usdQuotes(): List<DollarQuoteDto>
}
