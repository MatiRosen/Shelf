package com.rosenlabs.shelf.feature.exchangerate.data

import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.rosenlabs.shelf.ShelfDatabase
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.testing.CountingDispatcher
import com.rosenlabs.shelf.feature.exchangerate.data.local.FailingExchangeRateDao
import com.rosenlabs.shelf.feature.exchangerate.data.remote.DollarQuoteDto
import com.rosenlabs.shelf.feature.exchangerate.data.remote.InMemoryComparaDolarApi
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.math.BigDecimal
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class OfflineFirstExchangeRateRepositoryTest {

    private val api = InMemoryComparaDolarApi()
    private val io = CountingDispatcher()
    private lateinit var database: ShelfDatabase
    private lateinit var repository: OfflineFirstExchangeRateRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
        repository = OfflineFirstExchangeRateRepository(api, database.exchangeRateDao(), io)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `fetching calls the API on the IO dispatcher, not on the caller's thread`() = runTest {
        repository.fetchQuotes()

        assertTrue(io.dispatches > 0)
    }

    @Test
    fun `fetching maps every quote`() = runTest {
        val dto = DollarQuoteDto(slug = "balanz", prettyName = "Balanz", ask = 1641.0, url = "https://balanz.com")
        api.quotes = listOf(dto)

        assertEquals(DataResult.Success(listOf(dto.toDomain())), repository.fetchQuotes())
    }

    @Test
    fun `a fetch without connection is a domain error`() = runTest {
        api.failure = IOException("offline")

        assertEquals(DataResult.Failure(DataError.NO_CONNECTION), repository.fetchQuotes())
    }

    @Test
    fun `a saved rate is observed`() = runTest {
        val rate = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))

        assertEquals(DataResult.Success(Unit), repository.save(rate))

        repository.observeLatest().test { assertEquals(rate, awaitItem()) }
    }

    @Test
    fun `a rate Room cannot save is an unexpected error, not an exception`() = runTest {
        val rate = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))
        val full = OfflineFirstExchangeRateRepository(api, FailingExchangeRateDao(SQLiteFullException("disk full")), io)

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), full.save(rate))
    }
}
