package com.rosenlabs.shelf.core.network.di

import kotlinx.serialization.Serializable
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkModuleTest {

    @Test
    fun `requests give up after 15 seconds`() {
        val client = NetworkModule.okHttpClient()

        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(15_000, client.readTimeoutMillis)
        assertEquals(15_000, client.writeTimeoutMillis)
    }

    @Test
    fun `the debug build logs each request`() {
        assertTrue(NetworkModule.okHttpClient().interceptors.any { it is HttpLoggingInterceptor })
    }

    @Test
    fun `JSON ignores fields the app does not read`() {
        assertEquals(Item(1), NetworkModule.json().decodeFromString(Item.serializer(), """{"id":1,"new":true}"""))
    }

    @Serializable
    data class Item(val id: Int)
}
