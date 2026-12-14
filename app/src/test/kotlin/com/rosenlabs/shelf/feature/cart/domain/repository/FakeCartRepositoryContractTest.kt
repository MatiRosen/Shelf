package com.rosenlabs.shelf.feature.cart.domain.repository

class FakeCartRepositoryContractTest : CartRepositoryContract() {
    override fun repository(): CartRepository = FakeCartRepository()
}
