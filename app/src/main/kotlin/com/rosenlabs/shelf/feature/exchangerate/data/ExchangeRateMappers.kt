package com.rosenlabs.shelf.feature.exchangerate.data

import com.rosenlabs.shelf.core.network.toExactDecimal
import com.rosenlabs.shelf.feature.exchangerate.data.local.ExchangeRateEntity
import com.rosenlabs.shelf.feature.exchangerate.data.remote.DollarQuoteDto
import com.rosenlabs.shelf.feature.exchangerate.domain.model.DollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import kotlin.time.Instant

/*
 * Mappers between the exchange rate's DTOs, entities and domain models.
 * Data Mapper pattern (Martin Fowler, Patterns of Enterprise Application Architecture), see docs/design-patterns.md.
 */

fun DollarQuoteDto.toDomain(): DollarQuote = DollarQuote(
    slug = slug,
    name = name,
    displayName = prettyName ?: name.ifBlank { slug },
    ask = ask?.toExactDecimal(),
    url = url,
    slowChange = slowChange,
    stale = stale,
    lastSeenAt = lastSeenAt?.let(Instant::parseOrNull),
)

fun ExchangeRate.Live.toEntity(): ExchangeRateEntity =
    ExchangeRateEntity(arsPerUsd = arsPerUsd, provider = provider, fetchedAt = fetchedAt)

fun ExchangeRateEntity.toDomain(): ExchangeRate.Live =
    ExchangeRate.Live(arsPerUsd = arsPerUsd, provider = provider, fetchedAt = fetchedAt)
