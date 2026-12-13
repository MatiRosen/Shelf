package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.InvalidatingPagingSourceFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.feature.catalog.domain.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.CatalogRefresh
import com.rosenlabs.shelf.feature.catalog.domain.CatalogSnapshot
import com.rosenlabs.shelf.feature.catalog.domain.ObserveCatalogSnapshotsUseCase
import com.rosenlabs.shelf.feature.catalog.domain.PricedProduct
import com.rosenlabs.shelf.feature.catalog.domain.ProductSort
import com.rosenlabs.shelf.feature.catalog.domain.RefreshCatalogUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.ExchangeRate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import kotlin.time.Instant

/**
 * The catalog screen's state holder. Room's products are shown at once, page by page; [onAction] with
 * [CatalogAction.Refresh] (and opening the screen) only refreshes them, in products and rate at the same time.
 */
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val observeCatalogSnapshots: ObserveCatalogSnapshotsUseCase,
    private val pagingSources: CatalogPagingSourceFactory,
    private val refreshCatalog: RefreshCatalogUseCase,
    private val priceFormatter: PriceFormatter,
    minuteTicker: MinuteTicker,
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshState())
    private val locale = MutableStateFlow(Locale.getDefault())

    private val query: Flow<CatalogQuery> = combine(
        savedStateHandle.getStateFlow(KEY_SEARCH, ""),
        savedStateHandle.getStateFlow<String?>(KEY_CATEGORY, null),
        savedStateHandle.getStateFlow(KEY_SORT, ProductSort.TITLE_ASCENDING),
    ) { search, category, sort -> CatalogQuery(search, category, sort) }

    /** The catalog for the query, renewed whenever the products or the rate change. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val snapshot: StateFlow<CatalogSnapshot?> = query.flatMapLatest { observeCatalogSnapshots(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** The query is combined on its own too, so the search field shows what was typed without waiting for Room. */
    val uiState: StateFlow<CatalogUiState> = combine(
        query,
        snapshot.filterNotNull(),
        refreshState,
        locale,
        minuteTicker.ticks(),
    ) { query, snapshot, refresh, locale, now ->
        uiState(query, snapshot, refresh, locale, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialState())

    /**
     * The matching products, page by page (Paging 3). They come beside [uiState] because a PagingData is a stream to
     * collect, not a value. A new query starts from the top; a newer snapshot of the same query, or a new language,
     * reloads the pages around where the user is.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val products: Flow<PagingData<ProductItem>> = snapshot.filterNotNull()
        .map { it.query }
        .distinctUntilChanged()
        .flatMapLatest { pages() }
        .cachedIn(viewModelScope)

    init {
        refresh()
    }

    fun onAction(action: CatalogAction) {
        when (action) {
            is CatalogAction.SearchChanged -> savedStateHandle[KEY_SEARCH] = action.text
            is CatalogAction.CategorySelected -> savedStateHandle[KEY_CATEGORY] = action.category
            is CatalogAction.SortSelected -> savedStateHandle[KEY_SORT] = action.sort
            CatalogAction.ClearFilters -> {
                savedStateHandle[KEY_SEARCH] = ""
                savedStateHandle[KEY_CATEGORY] = null
            }
            CatalogAction.Refresh -> refresh()
            CatalogAction.RefreshErrorShown -> refreshState.update { it.copy(errorToShow = null) }
        }
    }

    /** Prices are formatted for [locale], the app's language. The route calls this when the language changes. */
    fun onLocaleChanged(locale: Locale) {
        this.locale.value = locale
    }

    /** The pages of the current query. Each source reads the latest snapshot, in the language of the moment. */
    private fun pages(): Flow<PagingData<ProductItem>> = channelFlow {
        val sources = InvalidatingPagingSourceFactory {
            pagingSources.create(checkNotNull(snapshot.value)) { it.toItem(locale.value) }
        }
        launch { combine(snapshot, locale) { _, _ -> }.drop(1).collect { sources.invalidate() } }
        Pager(PAGING_CONFIG, pagingSourceFactory = sources).flow.collect { send(it) }
    }

    private fun refresh() {
        if (refreshState.value.isRefreshing) return
        // A new attempt makes the last error stale: it must not show while the retry runs.
        refreshState.update { it.copy(isRefreshing = true, errorToShow = null) }
        viewModelScope.launch {
            val result = refreshCatalog()
            refreshState.value = RefreshState(isRefreshing = false, lastResult = result, errorToShow = result.error)
        }
    }

    private fun initialState() = CatalogUiState(
        search = savedStateHandle[KEY_SEARCH] ?: "",
        selectedCategory = savedStateHandle[KEY_CATEGORY],
        sort = savedStateHandle[KEY_SORT] ?: ProductSort.TITLE_ASCENDING,
    )

    private fun uiState(
        query: CatalogQuery,
        snapshot: CatalogSnapshot,
        refresh: RefreshState,
        locale: Locale,
        now: Instant,
    ): CatalogUiState {
        val body = body(snapshot.overview, refresh)
        return CatalogUiState(
            search = query.search,
            selectedCategory = query.category,
            sort = query.sort,
            categories = snapshot.overview.categories.map { slug ->
                CategoryChip(slug, categoryLabel(slug), isSelected = slug == query.category)
            },
            body = body,
            rateLine = rateLine(snapshot.rate, refresh, locale, now),
            isRefreshing = refresh.isRefreshing && body !is CatalogBody.Loading,
            refreshError = refresh.errorToShow.takeIf { body !is CatalogBody.Error },
        )
    }

    private fun body(overview: CatalogOverview, refresh: RefreshState): CatalogBody {
        val productsRefresh = refresh.lastResult?.products
        return when {
            overview.matchCount > 0 -> CatalogBody.Products
            overview.catalogSize > 0 -> CatalogBody.NoResults
            refresh.isRefreshing || productsRefresh == null -> CatalogBody.Loading
            productsRefresh is DataResult.Failure -> CatalogBody.Error(productsRefresh.error)
            else -> CatalogBody.EmptyCatalog
        }
    }

    private fun rateLine(rate: ExchangeRate, refresh: RefreshState, locale: Locale, now: Instant): RateLine {
        val rateText = priceFormatter.format(Money(rate.arsPerUsd, Currency.ARS), locale)
        return when (rate) {
            is ExchangeRate.Live -> RateLine.Live(
                rateText = rateText,
                provider = rate.provider,
                age = ageBetween(rate.fetchedAt, now),
                isOffline = (refresh.lastResult?.rate as? DataResult.Failure)?.error == DataError.NO_CONNECTION,
            )
            is ExchangeRate.Reference -> RateLine.Reference(rateText)
        }
    }

    private fun PricedProduct.toItem(locale: Locale) = ProductItem(
        id = product.id,
        title = product.title,
        priceText = priceFormatter.format(price, locale),
        imageUrl = product.imageUrl,
    )

    /** The last refresh: whether one is running, how the last one went, and the error the screen has not shown. */
    private data class RefreshState(
        val isRefreshing: Boolean = false,
        val lastResult: CatalogRefresh? = null,
        val errorToShow: DataError? = null,
    )

    private companion object {
        const val KEY_SEARCH = "search"
        const val KEY_CATEGORY = "category"
        const val KEY_SORT = "sort"
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val PAGE_SIZE = 30

        /**
         * Pages of 30, with placeholders so the list knows its length and keeps every position. Scrolling more than
         * three pages past the loaded ones (a fling) jumps there instead of reading every page on the way.
         */
        val PAGING_CONFIG = PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = true, jumpThreshold = PAGE_SIZE * 3)
    }
}
