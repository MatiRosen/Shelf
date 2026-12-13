package com.rosenlabs.shelf.feature.catalog.presentation

import java.util.Locale

/** The catalog states with two screenshots each (phone light Spanish, tablet dark English). */
enum class CatalogStateSample(val state: (Locale) -> CatalogUiState) {
    LOADING({ CatalogPreviewData.loading }),
    ERROR({ CatalogPreviewData.error }),
    EMPTY({ CatalogPreviewData.empty }),
    NO_RESULTS(CatalogPreviewData::noResults),
    OFFLINE(CatalogPreviewData::offline),
    REFERENCE_RATE(CatalogPreviewData::referenceRate),
    ;

    val fileName: String get() = name.lowercase(Locale.ROOT)
}
