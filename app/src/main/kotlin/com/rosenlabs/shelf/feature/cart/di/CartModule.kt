package com.rosenlabs.shelf.feature.cart.di

import com.rosenlabs.shelf.feature.cart.data.RoomCartRepository
import com.rosenlabs.shelf.feature.cart.domain.repository.CartRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CartModule {

    @Binds
    abstract fun cartRepository(repository: RoomCartRepository): CartRepository
}
