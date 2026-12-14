package com.rosenlabs.shelf.feature.exchangerate.domain.model

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.ReferenceRateProvider
import java.math.BigDecimal
import kotlin.time.Instant

/** How many pesos one US dollar costs, and where that number comes from. */
sealed interface ExchangeRate {
    val arsPerUsd: BigDecimal

    /** The best buy rate on comparadolar: [provider]'s ask price at [fetchedAt]. */
    data class Live(
        override val arsPerUsd: BigDecimal,
        val provider: String,
        val fetchedAt: Instant,
    ) : ExchangeRate

    /** The rate prices use while no live rate was ever fetched (see [ReferenceRateProvider]). */
    data class Reference(override val arsPerUsd: BigDecimal) : ExchangeRate
}

/** Converts a dollar [price] to pesos. The result is exact: rounding happens only when it is displayed. */
fun ExchangeRate.toArs(price: Money): Money {
    require(price.currency == Currency.USD) { "Only USD converts to ARS, not ${price.currency}" }
    return Money(price.amount.multiply(arsPerUsd), Currency.ARS)
}
