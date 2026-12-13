package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.annotation.StringRes
import com.rosenlabs.shelf.R
import java.util.Locale

/** A category's display name: a translated string for FakeStore's categories, the slug for any other. */
sealed interface CategoryLabel {
    data class Known(@param:StringRes val name: Int) : CategoryLabel
    data class Unknown(val name: String) : CategoryLabel
}

fun categoryLabel(slug: String): CategoryLabel = when (slug) {
    "electronics" -> CategoryLabel.Known(R.string.category_electronics)
    "jewelery" -> CategoryLabel.Known(R.string.category_jewelery)
    "men's clothing" -> CategoryLabel.Known(R.string.category_mens_clothing)
    "women's clothing" -> CategoryLabel.Known(R.string.category_womens_clothing)
    else -> CategoryLabel.Unknown(slug.replaceFirstChar { it.titlecase(Locale.ROOT) })
}
