package com.rosenlabs.shelf.feature.catalog.domain.model

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult

/** How a catalog refresh went: the products' result and the exchange rate's. */
data class CatalogRefresh(val products: DataResult<Unit>, val rate: DataResult<Unit>) {

    /** The error to report, if any: the products' first, because without products there is nothing to price. */
    val error: DataError?
        get() = (products as? DataResult.Failure)?.error ?: (rate as? DataResult.Failure)?.error
}
