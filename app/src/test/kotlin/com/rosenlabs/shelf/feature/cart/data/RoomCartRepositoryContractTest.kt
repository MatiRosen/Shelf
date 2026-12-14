package com.rosenlabs.shelf.feature.cart.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.ShelfDatabase
import com.rosenlabs.shelf.feature.cart.domain.repository.CartRepository
import com.rosenlabs.shelf.feature.cart.domain.repository.CartRepositoryContract
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomCartRepositoryContractTest : CartRepositoryContract() {

    private lateinit var database: ShelfDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    override fun repository(): CartRepository = RoomCartRepository(database)
}
