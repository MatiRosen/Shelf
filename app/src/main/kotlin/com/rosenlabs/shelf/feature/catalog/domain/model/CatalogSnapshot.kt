package com.rosenlabs.shelf.feature.catalog.domain.model

import com.rosenlabs.shelf.feature.catalog.domain.usecase.GetCatalogPageUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate

/**
 * The catalog for one [query] at one moment: its [overview], and the [rate] its prices use. Its products are read
 * page by page with [GetCatalogPageUseCase].
 *
 * [revision] counts the changes since the query started to be observed. A newer snapshot means the products or the
 * rate changed, so pages read from an older one may be stale.
 */
data class CatalogSnapshot(
    val query: CatalogQuery,
    val overview: CatalogOverview,
    val rate: ExchangeRate,
    val revision: Int,
)
