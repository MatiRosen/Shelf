package com.rosenlabs.shelf.core.network

import java.math.BigDecimal

/**
 * The decimal a JSON number was written as. DTOs read numbers as `Double`, the type JSON gives; this turns one into
 * an exact decimal without the `.0` that `Double` adds to whole numbers: `109.95` → 109.95, `1641` → 1641.
 */
fun Double.toExactDecimal(): BigDecimal {
    val decimal = toBigDecimal().stripTrailingZeros()
    return if (decimal.scale() < 0) decimal.setScale(0) else decimal
}
