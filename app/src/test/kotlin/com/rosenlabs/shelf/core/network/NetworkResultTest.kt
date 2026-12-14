package com.rosenlabs.shelf.core.network

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.testing.CountingDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.create
import retrofit2.http.GET
import kotlin.coroutines.ContinuationInterceptor

class NetworkResultTest {

    private val server = MockWebServer()
    private val network = CountingDispatcher()
    private lateinit var api: TestApi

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
    fun `an answer the app can read is a success`() = runTest {
        server.enqueue(MockResponse.Builder().body("""[{"id":1,"unknown":"ignored"}]""").build())

        assertEquals(DataResult.Success(listOf(TestItem(1))), networkResult(network) { api.items() })
    }

    @Test
    fun `an HTTP error is unexpected`() = runTest {
        server.enqueue(MockResponse.Builder().code(500).build())

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), networkResult(network) { api.items() })
    }

    @Test
    fun `an empty body, as FakeStore sends for a missing id, is unexpected`() = runTest {
        server.enqueue(MockResponse.Builder().body("").build())

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), networkResult(network) { api.items() })
    }

    @Test
    fun `a server that cannot be reached is no connection`() = runTest {
        server.close()

        assertEquals(DataResult.Failure(DataError.NO_CONNECTION), networkResult(network) { api.items() })
    }

    @Test
    fun `the call runs on the dispatcher it is given`() = runTest {
        val dispatcher = networkResult(network) { currentCoroutineContext()[ContinuationInterceptor] }

        assertEquals(DataResult.Success(network), dispatcher)
    }

    @Test
    fun `cancellation is rethrown, never mapped`() = runTest {
        val thrown = runCatching {
            networkResult<Unit>(network) { throw CancellationException("cancelled") }
        }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    interface TestApi {
        @GET("items")
        suspend fun items(): List<TestItem>
    }

    @Serializable
    data class TestItem(val id: Int)
}
