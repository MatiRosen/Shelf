package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.rosenlabs.shelf.core.dispatchers.DefaultDispatcher
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogSnapshot
import com.rosenlabs.shelf.feature.catalog.domain.model.PricedProduct
import com.rosenlabs.shelf.feature.catalog.domain.usecase.GetCatalogPageUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Reads one [CatalogSnapshot]'s products for Paging 3, by position: a page's key is the position of its first
 * product. Paging stays in presentation; the domain only reads pages (see the Paging decision in the Brain). Pages
 * say how many products come before and after them, so the list keeps its positions when a newer snapshot replaces
 * this source, and a fling far down reloads where it lands instead of reading every page on the way.
 */
internal class CatalogPagingSource(
    private val snapshot: CatalogSnapshot,
    private val getPage: GetCatalogPageUseCase,
    private val dispatcher: CoroutineDispatcher,
    private val toItem: (PricedProduct) -> ProductItem,
) : PagingSource<Int, ProductItem>() {

    override val jumpingSupported: Boolean = true

    /** Reads, prices and formats the page on [dispatcher], never on the main thread. */
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProductItem> = withContext(dispatcher) {
        val key = params.key ?: 0
        // A prepend's key is where the page after it starts, so it reads the products just before that position.
        val start = if (params is LoadParams.Prepend) (key - params.loadSize).coerceAtLeast(0) else key
        val limit = if (params is LoadParams.Prepend) key - start else params.loadSize
        val products = getPage(snapshot, start, limit)
        LoadResult.Page(
            data = products.map(toItem),
            prevKey = start.takeIf { it > 0 },
            nextKey = (start + products.size).takeIf { products.size == limit },
            itemsBefore = start,
            itemsAfter = (snapshot.overview.matchCount - start - products.size).coerceAtLeast(0),
        )
    }

    /** Reloads around the product the user was looking at. */
    override fun getRefreshKey(state: PagingState<Int, ProductItem>): Int? =
        state.anchorPosition?.let { (it - state.config.initialLoadSize / 2).coerceAtLeast(0) }
}

/** Makes the paging source of each snapshot, with the dispatcher its pages are read on. */
class CatalogPagingSourceFactory @Inject constructor(
    private val getCatalogPage: GetCatalogPageUseCase,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    internal fun create(
        snapshot: CatalogSnapshot,
        toItem: (PricedProduct) -> ProductItem,
    ): PagingSource<Int, ProductItem> = CatalogPagingSource(snapshot, getCatalogPage, dispatcher, toItem)
}
