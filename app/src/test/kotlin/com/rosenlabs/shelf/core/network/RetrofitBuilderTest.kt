package com.rosenlabs.shelf.core.network

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.create
import retrofit2.http.GET

class RetrofitBuilderTest {

    private val server = MockWebServer()

    @Before
    fun setUp() {
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `builds the HTTP client when the first call starts, not with the API`() = runTest {
        server.enqueue(MockResponse.Builder().body("[]").build())
        var built = 0
        val client by lazy { built++; OkHttpClient() }

        val api = buildRetrofit(server.url("/").toString(), { client }, networkJson).create<TestApi>()
        assertEquals(0, built)

        api.items()
        assertEquals(1, built)
    }

    interface TestApi {
        @GET("items")
        suspend fun items(): List<Int>
    }
}
