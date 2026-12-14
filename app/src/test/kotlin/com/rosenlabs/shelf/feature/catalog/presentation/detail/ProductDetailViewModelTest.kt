package com.rosenlabs.shelf.feature.catalog.presentation.detail

import app.cash.turbine.test
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.core.testing.MainDispatcherRule
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.catalog.domain.usecase.ObserveProductUseCase
import com.rosenlabs.shelf.feature.catalog.presentation.CategoryLabel
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import com.rosenlabs.shelf.feature.exchangerate.domain.repository.FakeExchangeRateRepository
import com.rosenlabs.shelf.feature.exchangerate.domain.usecase.ObserveExchangeRateUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale
import kotlin.time.Instant

class ProductDetailViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository().apply {
        latest.value = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))
    }
    private val backpack = product(1, "Fjallraven Backpack", "men's clothing", "109.95", description = "Cotton bag")

    // Built on first use, inside the test: viewModelScope reads Dispatchers.Main when the ViewModel is created, and
    // property initializers run before MainDispatcherRule sets it.
    private val viewModel by lazy {
        ProductDetailViewModel(
            ObserveProductUseCase(
                products,
                ObserveExchangeRateUseCase(rates) { ExchangeRate.Reference(BigDecimal("1650")) },
            ),
            PriceFormatter(),
        ).apply { onLocaleChanged(Locale.US) }
    }

    private fun detail(priceText: String, ratingText: String) = ProductDetailUiState.Content(
        ProductDetail(
            id = 1,
            title = "Fjallraven Backpack",
            priceText = priceText,
            imageUrl = "https://fakestoreapi.com/img/1.png",
            category = CategoryLabel.Known(R.string.category_mens_clothing),
            ratingText = ratingText,
            ratingCount = 120,
            description = "Cotton bag",
        ),
    )

    @Test
    fun `loads until a product is shown`() = runTest {
        viewModel.uiState.test { assertEquals(ProductDetailUiState.Loading, awaitItem()) }
    }

    @Test
    fun `shows the product with its price and rating formatted`() = runTest {
        products.products.value = listOf(backpack)

        viewModel.uiState.test {
            awaitItem()
            viewModel.show(1)
            assertEquals(detail("ARS 180,427.95", "3.9"), expectMostRecentItem())

            viewModel.onLocaleChanged(Locale.forLanguageTag("es-AR"))
            assertEquals(detail("$ 180.427,95", "3,9"), awaitItem())
        }
    }

    @Test
    fun `a product a refresh removed is not found`() = runTest {
        products.products.value = listOf(backpack)

        viewModel.uiState.test {
            awaitItem()
            viewModel.show(1)
            expectMostRecentItem()
            products.products.value = emptyList()
            assertEquals(ProductDetailUiState.NotFound, awaitItem())
        }
    }

    @Test
    fun `showing another product loads it`() = runTest {
        products.products.value = listOf(backpack, product(9, "WD Hard Drive"))

        viewModel.uiState.test {
            awaitItem()
            viewModel.show(1)
            expectMostRecentItem()
            viewModel.show(9)
            assertEquals(9, (expectMostRecentItem() as ProductDetailUiState.Content).product.id)
        }
    }
}
