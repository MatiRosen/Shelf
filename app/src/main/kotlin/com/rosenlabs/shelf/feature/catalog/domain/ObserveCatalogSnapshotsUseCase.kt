package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.feature.exchangerate.domain.ObserveExchangeRateUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.withIndex
import javax.inject.Inject

/** The catalog for a query: a new [CatalogSnapshot] every time the cached products or the rate change. */
class ObserveCatalogSnapshotsUseCase @Inject constructor(
    private val products: ProductRepository,
    private val observeExchangeRate: ObserveExchangeRateUseCase,
) {
    operator fun invoke(query: CatalogQuery): Flow<CatalogSnapshot> =
        combine(products.observeChanges(), observeExchangeRate()) { _, rate -> rate }
            .withIndex()
            .map { (revision, rate) -> CatalogSnapshot(query, products.overview(query), rate, revision) }
}
