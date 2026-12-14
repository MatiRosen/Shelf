package com.rosenlabs.shelf.core.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * A Retrofit for [baseUrl] that reads JSON with [json] and asks for the app's [client] only when a call starts.
 *
 * Building an `OkHttpClient` creates its SSL context, which takes about 170 ms. Retrofit gets a call factory that
 * stands in for the client, so building an API (which Hilt does on the main thread, with the screen's ViewModel)
 * builds no client: the first call does, on the dispatcher [networkResult] runs it on.
 *
 * Proxy pattern, as a virtual proxy: https://refactoring.guru/es/design-patterns/proxy
 */
fun buildRetrofit(baseUrl: String, client: () -> OkHttpClient, json: Json): Retrofit =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .callFactory { request -> client().newCall(request) }
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
