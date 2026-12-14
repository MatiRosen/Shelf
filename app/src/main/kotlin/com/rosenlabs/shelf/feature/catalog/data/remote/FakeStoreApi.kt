package com.rosenlabs.shelf.feature.catalog.data.remote

import retrofit2.http.GET

/** The FakeStore API (https://fakestoreapi.com). It only seeds the catalog: its writes are not persisted. */
interface FakeStoreApi {

    @GET("products")
    suspend fun products(): List<ProductDto>
}
