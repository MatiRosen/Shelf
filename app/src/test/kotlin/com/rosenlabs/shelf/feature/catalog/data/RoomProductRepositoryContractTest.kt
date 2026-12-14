package com.rosenlabs.shelf.feature.catalog.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.ShelfDatabase
import com.rosenlabs.shelf.feature.catalog.data.remote.InMemoryFakeStoreApi
import com.rosenlabs.shelf.feature.catalog.data.remote.ProductDto
import com.rosenlabs.shelf.feature.catalog.domain.model.Product
import com.rosenlabs.shelf.feature.catalog.domain.repository.ProductRepository
import com.rosenlabs.shelf.feature.catalog.domain.repository.ProductRepositoryContract
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomProductRepositoryContractTest : ProductRepositoryContract() {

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

    /**
     * Stores [products] the way the app does: one refresh from the API with every product, then one with the products
     * on sale only, so the others become discontinued.
     */
    override suspend fun repositoryWith(vararg products: Product): ProductRepository {
        val api = InMemoryFakeStoreApi().apply { this.products = products.map { it.toDto() } }
        val dispatcher = UnconfinedTestDispatcher()
        return OfflineFirstProductRepository(api, database, dispatcher, dispatcher).also { repository ->
            repository.refresh()
            api.products = products.filterNot { it.isDiscontinued }.map { it.toDto() }
            repository.refresh()
        }
    }

    private fun Product.toDto() = ProductDto(
        id = id,
        title = title,
        price = price.amount.toDouble(),
        description = description,
        category = category,
        image = imageUrl,
    )
}
