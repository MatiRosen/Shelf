package com.rosenlabs.shelf.feature.cart.domain

class FakeCartRepositoryContractTest : CartRepositoryContract() {
    override fun repository(): CartRepository = FakeCartRepository()
}
