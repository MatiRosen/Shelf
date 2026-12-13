package com.rosenlabs.shelf.core.format

import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.Money
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import javax.inject.Inject

/**
 * Formats money for the app's language: `$ 180.427,95` in Spanish (es-AR conventions), `ARS 180,427.95` in any other
 * language. Two decimals, rounded half up: the only place an amount is rounded. ViewModels use it, never composables.
 */
class PriceFormatter @Inject constructor() {

    fun format(money: Money, locale: Locale): String {
        val spanish = locale.language == SPANISH
        val symbols = DecimalFormatSymbols(Locale.ROOT).apply {
            groupingSeparator = if (spanish) '.' else ','
            decimalSeparator = if (spanish) ',' else '.'
        }
        val number = DecimalFormat(PATTERN, symbols).apply { roundingMode = RoundingMode.HALF_UP }.format(money.amount)
        val symbol = when (money.currency) {
            Currency.ARS -> if (spanish) "$" else "ARS"
            Currency.USD -> "US$"
        }
        return "$symbol$NO_BREAK_SPACE$number"
    }

    private companion object {
        const val SPANISH = "es"
        const val PATTERN = "#,##0.00"
        const val NO_BREAK_SPACE = ' '
    }
}
