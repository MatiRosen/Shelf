package com.rosenlabs.shelf.feature.catalog.domain.repository

import com.rosenlabs.shelf.feature.catalog.domain.model.Product

class FakeProductRepositoryContractTest : ProductRepositoryContract() {

    override suspend fun repositoryWith(vararg products: Product): ProductRepository =
        FakeProductRepository().apply { this.products.value = products.toList() }
}
