package com.rosenlabs.shelf.feature.exchangerate.di

import com.rosenlabs.shelf.core.network.networkJson
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class ExchangeRateModuleTest {

    @Test
    fun `the comparadolar API leaves the HTTP client unbuilt until its first call`() {
        var built = 0

        ExchangeRateModule.comparaDolarApi({ built++; OkHttpClient() }, networkJson)

        assertEquals(0, built)
    }
}
