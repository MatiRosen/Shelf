package com.rosenlabs.shelf.core.domain

import java.math.BigDecimal

/**
 * An exact amount of money in one [currency]. Amounts are never `Double`: arithmetic is exact and rounding happens
 * only when an amount is displayed.
 */
data class Money(val amount: BigDecimal, val currency: Currency)

/** The currencies the app handles: FakeStore prices are in [USD] and the app shows them in [ARS]. */
enum class Currency { USD, ARS }
