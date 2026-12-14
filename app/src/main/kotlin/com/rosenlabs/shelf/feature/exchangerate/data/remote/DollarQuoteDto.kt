package com.rosenlabs.shelf.feature.exchangerate.data.remote

import kotlinx.serialization.Serializable

/** One entry of `GET /usd`. Only the fields the rate policy reads; the rest are ignored. */
@Serializable
data class DollarQuoteDto(
    val slug: String,
    val name: String = "",
    val prettyName: String? = null,
    val ask: Double? = null,
    val url: String? = null,
    val slowChange: Boolean = false,
    val stale: Boolean? = null,
    val lastSeenAt: String? = null,
)
