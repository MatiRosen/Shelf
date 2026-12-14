package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.lifecycle.SavedStateHandle
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.core.testing.MainDispatcherRule
import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.catalog.domain.usecase.GetCatalogPageUseCase
import com.rosenlabs.shelf.feature.catalog.domain.usecase.ObserveCatalogSnapshotsUseCase
import com.rosenlabs.shelf.feature.catalog.domain.usecase.RefreshCatalogUseCase
import com.rosenlabs.shelf.feature.catalog.presentation.CategoryLabel
import com.rosenlabs.shelf.feature.exchangerate.domain.model.BestBuyRatePolicy
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.model.dollarQuote
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.ObserveExchangeRateUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.RefreshExchangeRateUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class CatalogViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    // Main is unconfined, so every emission has happened by the time a test looks: tests read the latest state
    // (expectMostRecentItem) instead of counting emissions, which would include the StateFlow's initial value.

    private val now = Instant.parse("2026-12-13T06:00:00Z")
    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository().apply {
        quotesResult = DataResult.Success(listOf(dollarQuote("balanz", "1641")))
    }
    private val ticker = FakeMinuteTicker(now)
    private val savedState = SavedStateHandle()

    private val backpack = product(1, "Fjallraven Backpack", "men's clothing", "109.95")
    private val drive = product(9, "WD Hard Drive", "electronics", "64")
    private val balanz = ExchangeRate.Live(BigDecimal("1641"), "Balanz", now)

    private fun viewModel(locale: Locale = Locale.US) = CatalogViewModel(
        savedStateHandle = savedState,
        observeCatalogSnapshots = ObserveCatalogSnapshotsUseCase(
            products,
            ObserveExchangeRateUseCase(rates) { ExchangeRate.Reference(BigDecimal("1650")) },
        ),
        pagingSources = CatalogPagingSourceFactory(GetCatalogPageUseCase(products), mainDispatcher.dispatcher),
        refreshCatalog = RefreshCatalogUseCase(
            products,
            RefreshExchangeRateUseCase(rates, BestBuyRatePolicy(), FakeClock(now)),
        ),
        priceFormatter = PriceFormatter(),
        minuteTicker = ticker,
    ).apply { onLocaleChanged(locale) }

    private fun item(id: Int, title: String, price: String) =
        ProductItem(id, title, price, "https://fakestoreapi.com/img/$id.png")

    @Test
    fun `shows loading while the first refresh runs with nothing cached`() = runTest {
        products.refreshGate = CompletableDeferred()

        viewModel().uiState.test {
            assertEquals(CatalogBody.Loading, expectMostRecentItem().body)
        }
    }

    @Test
    fun `refreshes once when it opens`() = runTest {
        viewModel()

        assertEquals(1, products.refreshCount)
        assertEquals(1, rates.fetchCount)
    }

    @Test
    fun `shows the cached products priced in pesos`() = runTest {
        products.products.value = listOf(drive, backpack)
        rates.latest.value = balanz
        val viewModel = viewModel()

        viewModel.uiState.test { assertEquals(CatalogBody.Products, expectMostRecentItem().body) }
        assertEquals(
            listOf(item(1, "Fjallraven Backpack", "ARS 180,427.95"), item(9, "WD Hard Drive", "ARS 105,024.00")),
            viewModel.products.asSnapshot(),
        )
    }

    @Test
    fun `formats prices for the app's language`() = runTest {
        products.products.value = listOf(backpack)
        rates.latest.value = balanz
        val viewModel = viewModel()

        assertEquals("ARS 180,427.95", viewModel.products.asSnapshot().single().priceText)
        viewModel.onLocaleChanged(Locale.forLanguageTag("es-AR"))
        assertEquals("$ 180.427,95", viewModel.products.asSnapshot().single().priceText)
    }

    @Test
    fun `a new rate reprices the listed products`() = runTest {
        products.products.value = listOf(drive)
        rates.quotesResult = DataResult.Failure(DataError.NO_CONNECTION)
        val viewModel = viewModel()
        assertEquals("ARS 105,600.00", viewModel.products.asSnapshot().single().priceText)

        rates.latest.value = balanz

        assertEquals("ARS 105,024.00", viewModel.products.asSnapshot().single().priceText)
    }

    @Test
    fun `a product changed by a refresh shows changed`() = runTest {
        products.products.value = listOf(drive)
        val viewModel = viewModel()
        assertEquals("WD Hard Drive", viewModel.products.asSnapshot().single().title)

        products.products.value = listOf(drive.copy(title = "WD Drive 2 TB"))

        assertEquals("WD Drive 2 TB", viewModel.products.asSnapshot().single().title)
    }

    @Test
    fun `pages through a long catalog as the user scrolls`() = runTest {
        products.products.value = (1..100).map { product(it, title = "Product %03d".format(it)) }
        val viewModel = viewModel()

        assertEquals(90, viewModel.products.asSnapshot().size)
        assertEquals(100, viewModel.products.asSnapshot { scrollTo(index = 99) }.size)
    }

    @Test
    fun `a fling far down the list jumps ahead instead of loading every page on the way`() = runTest {
        products.products.value = (1..1_000).map { product(it, title = "Product %04d".format(it)) }
        val viewModel = viewModel()

        val loaded = viewModel.products.asSnapshot { flingTo(index = 900) }

        // Without jumps the list would hold every product from the first one down to where the fling ends.
        assertTrue("the first loaded product is ${loaded.first().id}", loaded.first().id > 1)
        assertTrue("loaded ${loaded.size} products", loaded.size < 300)
    }

    @Test
    fun `an empty answer from the API is an empty catalog`() = runTest {
        viewModel().uiState.test {
            assertEquals(CatalogBody.EmptyCatalog, expectMostRecentItem().body)
        }
    }

    @Test
    fun `with nothing cached, a failed refresh is a full-screen error and no snackbar`() = runTest {
        products.refreshResult = DataResult.Failure(DataError.NO_CONNECTION)

        viewModel().uiState.test {
            val state = expectMostRecentItem()
            assertEquals(CatalogBody.Error(DataError.NO_CONNECTION), state.body)
            assertNull(state.refreshError)
        }
    }

    @Test
    fun `retrying from the error shows loading, then the products`() = runTest {
        products.refreshResult = DataResult.Failure(DataError.UNEXPECTED)
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertEquals(CatalogBody.Error(DataError.UNEXPECTED), expectMostRecentItem().body)
            val gate = CompletableDeferred<Unit>()
            products.refreshGate = gate
            products.refreshResult = DataResult.Success(Unit)

            viewModel.onAction(CatalogAction.Refresh)
            assertEquals(CatalogBody.Loading, expectMostRecentItem().body)

            products.products.value = listOf(backpack)
            gate.complete(Unit)
            assertEquals(CatalogBody.Products, expectMostRecentItem().body)
        }
    }

    @Test
    fun `retrying from the error shows no snackbar while the retry runs`() = runTest {
        products.refreshResult = DataResult.Failure(DataError.NO_CONNECTION)
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertEquals(CatalogBody.Error(DataError.NO_CONNECTION), expectMostRecentItem().body)
            products.refreshGate = CompletableDeferred()

            viewModel.onAction(CatalogAction.Refresh)
            val retrying = expectMostRecentItem()

            assertEquals(CatalogBody.Loading, retrying.body)
            assertNull(retrying.refreshError)
        }
    }

    @Test
    fun `with products cached, a failed refresh keeps them and reports the error once`() = runTest {
        products.products.value = listOf(backpack)
        products.refreshResult = DataResult.Failure(DataError.NO_CONNECTION)
        val viewModel = viewModel()

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(CatalogBody.Products, state.body)
            assertEquals(DataError.NO_CONNECTION, state.refreshError)

            viewModel.onAction(CatalogAction.RefreshErrorShown)
            assertNull(expectMostRecentItem().refreshError)
        }
    }

    @Test
    fun `a refresh with products shows the pull indicator`() = runTest {
        products.products.value = listOf(backpack)
        products.refreshGate = CompletableDeferred()

        viewModel().uiState.test {
            assertTrue(expectMostRecentItem().isRefreshing)
        }
    }

    @Test
    fun `a refresh asked while one runs is ignored`() = runTest {
        products.refreshGate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onAction(CatalogAction.Refresh)

        assertEquals(1, products.refreshCount)
    }

    @Test
    fun `search, category and order filter the products and stay in the saved state`() = runTest {
        products.products.value = listOf(backpack, drive, product(2, "Casual Slim Fit Shirt", "men's clothing", "22.3"))
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(CatalogAction.CategorySelected("men's clothing"))
            viewModel.onAction(CatalogAction.SortSelected(ProductSort.PRICE_ASCENDING))
            viewModel.onAction(CatalogAction.SearchChanged("a"))
            advanceTimeBy(300)
            runCurrent()

            val state = expectMostRecentItem()
            assertEquals("a", state.search)
            assertEquals("men's clothing", state.selectedCategory)
            assertEquals(ProductSort.PRICE_ASCENDING, state.sort)
        }
        assertEquals(listOf(2, 1), viewModel.products.asSnapshot().map { it.id })
        assertEquals("a", savedState.get<String>("search"))
        assertEquals("men's clothing", savedState.get<String>("category"))
        assertEquals(ProductSort.PRICE_ASCENDING, savedState.get<ProductSort>("sort"))
    }

    @Test
    fun `the search waits 300 ms after the last keystroke`() = runTest {
        products.products.value = listOf(backpack, drive)
        val viewModel = viewModel()

        viewModel.uiState.test {
            viewModel.onAction(CatalogAction.SearchChanged("zzz"))
            advanceTimeBy(299)
            val typing = expectMostRecentItem()
            assertEquals("zzz", typing.search)
            assertEquals(CatalogBody.Products, typing.body)

            advanceTimeBy(1)
            runCurrent()
            assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
        }
    }

    @Test
    fun `every keystroke restarts the wait`() = runTest {
        products.products.value = listOf(backpack, drive)
        val viewModel = viewModel()

        viewModel.uiState.test {
            viewModel.onAction(CatalogAction.SearchChanged("z"))
            advanceTimeBy(200)
            viewModel.onAction(CatalogAction.SearchChanged("zz"))
            advanceTimeBy(299)
            assertEquals(CatalogBody.Products, expectMostRecentItem().body)

            advanceTimeBy(1)
            runCurrent()
            assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
        }
    }

    @Test
    fun `clearing the search, the category and the order apply at once`() = runTest {
        products.products.value = listOf(backpack, drive)
        savedState["search"] = "zzz"
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
            viewModel.onAction(CatalogAction.SearchChanged(""))
            runCurrent()
            assertEquals(CatalogBody.Products, expectMostRecentItem().body)

            viewModel.onAction(CatalogAction.CategorySelected("jewelery"))
            runCurrent()
            assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
        }
    }

    @Test
    fun `restores the query after process death`() = runTest {
        products.products.value = listOf(backpack, drive)
        savedState["search"] = "drive"
        val viewModel = viewModel()

        viewModel.uiState.test { assertEquals("drive", expectMostRecentItem().search) }
        assertEquals(listOf(9), viewModel.products.asSnapshot().map { it.id })
    }

    @Test
    fun `nothing matching is no results, and clearing the filters keeps the order`() = runTest {
        products.products.value = listOf(backpack, drive)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(CatalogAction.SortSelected(ProductSort.TITLE_DESCENDING))
            viewModel.onAction(CatalogAction.SearchChanged("lamp"))
            advanceTimeBy(300)
            runCurrent()
            assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)

            viewModel.onAction(CatalogAction.ClearFilters)
            val state = expectMostRecentItem()
            assertEquals("", state.search)
            assertEquals(ProductSort.TITLE_DESCENDING, state.sort)
        }
        assertEquals(listOf(9, 1), viewModel.products.asSnapshot().map { it.id })
    }

    @Test
    fun `the category chips mark the selected one`() = runTest {
        products.products.value = listOf(backpack, drive)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(CatalogAction.CategorySelected("electronics"))
            assertEquals(
                listOf(
                    CategoryChip("electronics", CategoryLabel.Known(R.string.category_electronics), true),
                    CategoryChip("men's clothing", CategoryLabel.Known(R.string.category_mens_clothing), false),
                ),
                expectMostRecentItem().categories,
            )
        }
    }

    @Test
    fun `the rate line names the live rate and its age, which follows the clock`() = runTest {
        products.products.value = listOf(backpack)
        rates.latest.value = balanz

        viewModel().uiState.test {
            assertEquals(
                RateLine.Live("ARS 1,641.00", "Balanz", Age.Minutes(0), isOffline = false),
                expectMostRecentItem().rateLine,
            )
            ticker.now.value = now + 5.minutes
            assertEquals(Age.Minutes(5), (expectMostRecentItem().rateLine as RateLine.Live).age)
        }
    }

    @Test
    fun `the rate line says offline when the rate refresh had no connection`() = runTest {
        products.products.value = listOf(backpack)
        rates.latest.value = balanz
        rates.quotesResult = DataResult.Failure(DataError.NO_CONNECTION)

        viewModel().uiState.test {
            assertTrue((expectMostRecentItem().rateLine as RateLine.Live).isOffline)
        }
    }

    @Test
    fun `without a live rate the prices use the reference rate`() = runTest {
        products.products.value = listOf(backpack)
        rates.quotesResult = DataResult.Failure(DataError.NO_CONNECTION)
        val viewModel = viewModel()

        viewModel.uiState.test { assertEquals(RateLine.Reference("ARS 1,650.00"), expectMostRecentItem().rateLine) }
        assertEquals("ARS 181,417.50", viewModel.products.asSnapshot().single().priceText)
    }

    @Test
    fun `no refresh error is reported when everything refreshed`() = runTest {
        products.products.value = listOf(backpack)

        viewModel().uiState.test {
            val state = expectMostRecentItem()
            assertNull(state.refreshError)
            assertFalse(state.isRefreshing)
        }
    }
}
