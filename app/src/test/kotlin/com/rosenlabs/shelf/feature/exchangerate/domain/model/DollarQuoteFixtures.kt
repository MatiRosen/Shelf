package com.rosenlabs.shelf.feature.exchangerate.domain.model

import java.math.BigDecimal
import kotlin.time.Instant

/** A quote the policy trusts (not stale, with a link, not slow to change). Override what a test is about. */
@Suppress("LongParameterList") // A test builder: each field of DollarQuote can be set by name.
fun dollarQuote(
    slug: String,
    ask: String?,
    name: String = slug,
    url: String? = "https://example.com/$slug",
    slowChange: Boolean = false,
    stale: Boolean? = false,
    lastSeenAt: Instant? = null,
) = DollarQuote(
    slug = slug,
    name = name,
    displayName = slug.replaceFirstChar { it.titlecase() },
    ask = ask?.let(::BigDecimal),
    url = url,
    slowChange = slowChange,
    stale = stale,
    lastSeenAt = lastSeenAt,
)
