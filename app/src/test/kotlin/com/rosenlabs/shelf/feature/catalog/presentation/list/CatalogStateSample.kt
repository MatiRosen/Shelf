package com.rosenlabs.shelf.feature.catalog.presentation.list

import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import java.util.Locale

/**
 * The catalog states with two screenshots each (phone light Spanish, tablet dark English), and the products their
 * pages hold: none unless the state shows products.
 */
enum class CatalogStateSample(
    val state: (Locale) -> CatalogUiState,
    val items: (Locale) -> List<ProductItem> = { emptyList() },
) {
    LOADING({ CatalogPreviewData.loading }),
    ERROR({ CatalogPreviewData.error }),
    EMPTY({ CatalogPreviewData.empty }),
    NO_RESULTS(CatalogPreviewData::noResults),
    OFFLINE(CatalogPreviewData::offline, CatalogPreviewData::items),
    REFERENCE_RATE(CatalogPreviewData::referenceRate, CatalogPreviewData::referenceRateItems),
    ;

    val fileName: String get() = name.lowercase(Locale.ROOT)
}
