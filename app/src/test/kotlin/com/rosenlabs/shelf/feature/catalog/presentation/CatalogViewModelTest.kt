package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.core.testing.FakeClock
import com.rosenlabs.shelf.core.testing.MainDispatcherRule
import com.rosenlabs.shelf.feature.catalog.domain.FakeProductRepository
import com.rosenlabs.shelf.feature.catalog.domain.ObserveCatalogUseCase
import com.rosenlabs.shelf.feature.catalog.domain.ProductSort
import com.rosenlabs.shelf.feature.catalog.domain.RefreshCatalogUseCase
import com.rosenlabs.shelf.feature.catalog.domain.product
import com.rosenlabs.shelf.feature.exchangerate.domain.BestBuyRatePolicy
import com.rosenlabs.shelf.feature.exchangerate.domain.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.ObserveExchangeRateUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.RefreshExchangeRateUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.dollarQuote
import kotlinx.coroutines.CompletableDeferred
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
        observeCatalog = ObserveCatalogUseCase(
            products,
            ObserveExchangeRateUseCase(rates) { ExchangeRate.Reference(BigDecimal("1650")) },
        ),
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

        viewModel().uiState.test {
            assertEquals(
                CatalogBody.Products(
                    listOf(
                        item(1, "Fjallraven Backpack", "ARS 180,427.95"),
                        item(9, "WD Hard Drive", "ARS 105,024.00"),
                    ),
                ),
                expectMostRecentItem().body,
            )
        }
    }

    @Test
    fun `formats prices for the app's language`() = runTest {
        products.products.value = listOf(backpack)
        rates.latest.value = balanz
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertEquals(
                "ARS 180,427.95",
                (expectMostRecentItem().body as CatalogBody.Products).items.single().priceText,
            )
            viewModel.onLocaleChanged(Locale.forLanguageTag("es-AR"))
            assertEquals("$ 180.427,95", (expectMostRecentItem().body as CatalogBody.Products).items.single().priceText)
        }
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
            assertTrue(expectMostRecentItem().body is CatalogBody.Products)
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
            assertTrue(state.body is CatalogBody.Products)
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

            val state = expectMostRecentItem()
            assertEquals(listOf(2, 1), (state.body as CatalogBody.Products).items.map { it.id })
            assertEquals("a", state.search)
            assertEquals("men's clothing", state.selectedCategory)
            assertEquals(ProductSort.PRICE_ASCENDING, state.sort)
        }
        assertEquals("a", savedState.get<String>("search"))
        assertEquals("men's clothing", savedState.get<String>("category"))
        assertEquals(ProductSort.PRICE_ASCENDING, savedState.get<ProductSort>("sort"))
    }

    @Test
    fun `restores the query after process death`() = runTest {
        products.products.value = listOf(backpack, drive)
        savedState["search"] = "drive"

        viewModel().uiState.test {
            val state = expectMostRecentItem()
            assertEquals("drive", state.search)
            assertEquals(listOf(9), (state.body as CatalogBody.Products).items.map { it.id })
        }
    }

    @Test
    fun `nothing matching is no results, and clearing the filters keeps the order`() = runTest {
        products.products.value = listOf(backpack, drive)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(CatalogAction.SortSelected(ProductSort.TITLE_DESCENDING))
            viewModel.onAction(CatalogAction.SearchChanged("lamp"))
            assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)

            viewModel.onAction(CatalogAction.ClearFilters)
            val state = expectMostRecentItem()
            assertEquals(listOf(9, 1), (state.body as CatalogBody.Products).items.map { it.id })
            assertEquals("", state.search)
            assertEquals(ProductSort.TITLE_DESCENDING, state.sort)
        }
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

        viewModel().uiState.test {
            val state = expectMostRecentItem()
            assertEquals(RateLine.Reference("ARS 1,650.00"), state.rateLine)
            assertEquals("ARS 181,417.50", (state.body as CatalogBody.Products).items.single().priceText)
        }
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
