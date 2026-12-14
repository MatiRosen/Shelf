package com.rosenlabs.shelf.feature.catalog.data.remote

import com.rosenlabs.shelf.core.network.buildRetrofit
import com.rosenlabs.shelf.core.network.networkJson
import com.rosenlabs.shelf.core.testing.Fixtures
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.create

class FakeStoreApiTest {

    private val server = MockWebServer()
    private lateinit var api: FakeStoreApi

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient()
        api = buildRetrofit(server.url("/").toString(), { client }, networkJson).create()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `reads the 20 products of a real response`() = runTest {
        server.enqueue(MockResponse.Builder().body(Fixtures.read("/fakestore/products.json")).build())

        val products = api.products()

        assertEquals(20, products.size)
        assertEquals("Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops", products.first().title)
    }
}
