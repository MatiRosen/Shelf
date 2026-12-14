package com.rosenlabs.shelf.feature.exchangerate.data.remote

/** Answers with [quotes], or throws [failure] when it is set. */
class InMemoryComparaDolarApi : ComparaDolarApi {

    var quotes: List<DollarQuoteDto> = emptyList()
    var failure: Throwable? = null

    override suspend fun usdQuotes(): List<DollarQuoteDto> = failure?.let { throw it } ?: quotes
}
