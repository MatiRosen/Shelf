package com.rosenlabs.shelf.feature.catalog.data.remote

/** Answers with [products], or throws [failure] when it is set. */
class InMemoryFakeStoreApi : FakeStoreApi {

    var products: List<ProductDto> = emptyList()
    var failure: Throwable? = null

    override suspend fun products(): List<ProductDto> = failure?.let { throw it } ?: products
}
