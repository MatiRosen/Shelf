package com.rosenlabs.shelf.feature.catalog.di

import com.rosenlabs.shelf.core.network.networkJson
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogModuleTest {

    @Test
    fun `the FakeStore API leaves the HTTP client unbuilt until its first call`() {
        var built = 0

        CatalogModule.fakeStoreApi({ built++; OkHttpClient() }, networkJson)

        assertEquals(0, built)
    }
}
