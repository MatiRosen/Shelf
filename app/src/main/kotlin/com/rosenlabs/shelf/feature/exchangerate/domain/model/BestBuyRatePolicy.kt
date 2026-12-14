package com.rosenlabs.shelf.feature.exchangerate.domain.model

import java.math.BigDecimal
import javax.inject.Inject
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Picks today's best rate to buy dollars from comparadolar's quotes (see the prices decision in the Brain).
 *
 * It drops quotes that change slowly, are stale, have no link, have no positive ask or are on comparadolar's own
 * blacklist; then drops outliers more than 15% away from the median ask; and takes the lowest ask left.
 */
class BestBuyRatePolicy @Inject constructor() {

    /** The best rate among [quotes] as of [now], or null when no quote can be trusted. */
    fun bestRate(quotes: List<DollarQuote>, now: Instant): ExchangeRate.Live? {
        val trusted = quotes.mapNotNull { quote -> quote.trustedAsk(now)?.let { Candidate(quote, it) } }
        if (trusted.isEmpty()) return null
        val median = median(trusted.map { it.ask })
        val maxDistance = median.multiply(OUTLIER_BAND)
        return trusted
            .filter { (it.ask - median).abs() <= maxDistance }
            .minWithOrNull(compareBy<Candidate> { it.ask }.thenBy { it.quote.displayName })
            ?.let { ExchangeRate.Live(it.ask, it.quote.displayName, now) }
    }

    private fun DollarQuote.trustedAsk(now: Instant): BigDecimal? =
        ask?.takeIf { it.signum() > 0 && !slowChange && !isStale(now) && !url.isNullOrBlank() && !isBlacklisted() }

    /** comparadolar's own rule: the stale flag wins; without it, a quote unseen for 12 hours is stale. */
    private fun DollarQuote.isStale(now: Instant): Boolean =
        stale ?: (lastSeenAt == null || now - lastSeenAt >= STALE_AFTER)

    private fun DollarQuote.isBlacklisted(): Boolean = slug.lowercase() in BLACKLIST || name.lowercase() in BLACKLIST

    private fun median(values: List<BigDecimal>): BigDecimal {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]).divide(TWO)
    }

    private data class Candidate(val quote: DollarQuote, val ask: BigDecimal)

    private companion object {
        val OUTLIER_BAND = BigDecimal("0.15")
        val STALE_AFTER = 12.hours
        val TWO = BigDecimal(2)

        /** comparadolar.ar's blacklist (`public/market-constants.json` in its source), matched exactly. */
        val BLACKLIST = setOf("bbva", "pluscrypto")
    }
}
