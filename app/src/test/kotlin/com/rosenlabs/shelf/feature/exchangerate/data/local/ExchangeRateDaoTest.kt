package com.rosenlabs.shelf.feature.exchangerate.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.rosenlabs.shelf.ShelfDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class ExchangeRateDaoTest {

    private lateinit var database: ShelfDatabase
    private lateinit var dao: ExchangeRateDao

    private val balanz = ExchangeRateEntity(
        arsPerUsd = BigDecimal("1641"),
        provider = "Balanz",
        fetchedAt = Instant.parse("2026-12-13T06:00:00Z"),
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
        dao = database.exchangeRateDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `no rate is stored at first`() = runTest {
        dao.observeLatest().test { assertNull(awaitItem()) }
    }

    @Test
    fun `the latest rate replaces the previous one`() = runTest {
        val eluter = ExchangeRateEntity(
            arsPerUsd = BigDecimal("1782.0860301507535"),
            provider = "Eluter",
            fetchedAt = Instant.parse("2026-12-13T07:00:00Z"),
        )

        dao.upsert(balanz)
        dao.upsert(eluter)

        dao.observeLatest().test { assertEquals(eluter, awaitItem()) }
    }
}
