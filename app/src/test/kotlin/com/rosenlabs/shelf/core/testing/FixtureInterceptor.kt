package com.rosenlabs.shelf.core.testing

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** Answers each API request with its saved response from `app/src/test/resources`; anything else is a 404. */
object FixtureInterceptor : Interceptor {

    private val fixtures = mapOf(
        "fakestoreapi.com/products" to "/fakestore/products.json",
        "api.comparadolar.ar/usd" to "/comparadolar/usd-2026-12-13.json",
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val fixture = fixtures[request.url.host + request.url.encodedPath]
        val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
        return if (fixture == null) {
            response.code(404).message("No fixture").body("".toResponseBody()).build()
        } else {
            response.code(200).message("OK")
                .body(Fixtures.read(fixture).toResponseBody("application/json".toMediaType()))
                .build()
        }
    }
}
