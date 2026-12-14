package com.rosenlabs.shelf.feature.catalog.domain.model

import java.text.Normalizer
import java.util.Locale

private val combiningMarks = Regex("\\p{Mn}+")

/**
 * This text as the catalog search compares it: without surrounding spaces, in lowercase and without accents, so
 * "  Café " and "cafe" have the same key. A product matches a search when its title's key contains the search's key.
 */
fun String.toSearchKey(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(combiningMarks, "").lowercase(Locale.ROOT)
