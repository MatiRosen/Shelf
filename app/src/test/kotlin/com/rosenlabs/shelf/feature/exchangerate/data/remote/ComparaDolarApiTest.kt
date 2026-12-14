package com.rosenlabs.shelf.feature.exchangerate.data.remote

import com.rosenlabs.shelf.core.network.buildRetrofit
import com.rosenlabs.shelf.core.network.networkJson
import com.rosenlabs.shelf.core.testing.Fixtures
import com.rosenlabs.shelf.feature.exchangerate.data.toDomain
import com.rosenlabs.shelf.feature.exchangerate.domain.model.BestBuyRatePolicy
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.create
import java.math.BigDecimal
import kotlin.time.Instant

class ComparaDolarApiTest {

    private val server = MockWebServer()
    private lateinit var api: ComparaDolarApi

    @Before
    fun setUp() {
        server.start()
        server.enqueue(MockResponse.Builder().body(Fixtures.read("/comparadolar/usd-2026-12-13.json")).build())
        val client = OkHttpClient()
        api = buildRetrofit(server.url("/").toString(), { client }, networkJson).create()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `reads every quote of a real response`() = runTest {
        val quotes = api.usdQuotes().map { it.toDomain() }

        assertEquals(35, quotes.size)
        assertEquals(BigDecimal("1782.0860301507535"), quotes.single { it.slug == "eluter" }.ask)
    }

    @Test
    fun `the quotes of 2026-12-13 give Balanz at 1641`() = runTest {
        val now = Instant.parse("2026-12-13T06:00:00Z")

        val rate = BestBuyRatePolicy().bestRate(api.usdQuotes().map { it.toDomain() }, now)

        assertEquals(ExchangeRate.Live(BigDecimal("1641"), "Balanz", now), rate)
    }
}
