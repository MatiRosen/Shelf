package com.rosenlabs.shelf.feature.exchangerate.domain.model

import java.math.BigDecimal
import kotlin.time.Instant

/**
 * One provider's dollar quote on comparadolar.ar, as the API reports it. [BestBuyRatePolicy] decides which to
 * trust.
 */
data class DollarQuote(
    val slug: String,
    val name: String,
    val displayName: String,
    val ask: BigDecimal?,
    val url: String?,
    val slowChange: Boolean,
    val stale: Boolean?,
    val lastSeenAt: Instant?,
)
