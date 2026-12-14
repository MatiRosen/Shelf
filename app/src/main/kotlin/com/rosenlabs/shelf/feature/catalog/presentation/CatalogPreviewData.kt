@file:Suppress("MagicNumber") // Sample products and rates: data, not logic.

package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.rosenlabs.shelf.core.domain.Currency
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.Money
import com.rosenlabs.shelf.core.format.PriceFormatter
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetail
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailUiState
import com.rosenlabs.shelf.feature.catalog.presentation.list.Age
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogBody
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogUiState
import com.rosenlabs.shelf.feature.catalog.presentation.list.CategoryChip
import com.rosenlabs.shelf.feature.catalog.presentation.list.ProductItem
import com.rosenlabs.shelf.feature.catalog.presentation.list.RateLine
import kotlinx.coroutines.flow.MutableStateFlow
import java.math.BigDecimal
import java.util.Locale

/** Sample states with real FakeStore products at the rate of 2026-12-13 (Balanz, ARS 1641). */
internal object CatalogPreviewData {

    private val formatter = PriceFormatter()
    private val rate = BigDecimal("1641")

    private data class Sample(val id: Int, val title: String, val usd: String, val image: String)

    private val samples = listOf(
        Sample(1, "Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops", "109.95", "81fPKd-2AYL._AC_SL1500_t.png"),
        Sample(2, "Mens Casual Premium Slim Fit T-Shirts", "22.3", "71-3HjGNDUL._AC_SY879._SX._UX._SY._UY_t.png"),
        Sample(
            5,
            "John Hardy Women's Legends Naga Gold & Silver Dragon Station Chain Bracelet",
            "695",
            "71pWzhdJNwL._AC_UL640_QL65_ML3_t.png",
        ),
        Sample(9, "WD 2TB Elements Portable External Hard Drive - USB 3.0", "64", "61IBBVJvSDL._AC_SY879_t.png"),
        Sample(
            13,
            "Acer SB220Q bi 21.5 inches Full HD (1920 x 1080) IPS Ultra-Thin",
            "599",
            "81QpkIctqPL._AC_SX679_t.png",
        ),
        Sample(15, "BIYLACLESEN Women's 3-in-1 Snowboard Jacket Winter Coats", "56.99", "51Y5NI-I5jL._AC_UX679_t.png"),
    )

    private val categories = listOf("electronics", "jewelery", "men's clothing", "women's clothing")

    private fun ars(amount: BigDecimal, locale: Locale) = formatter.format(Money(amount, Currency.ARS), locale)

    private val referenceRate = BigDecimal("1650")

    private fun items(locale: Locale, arsPerUsd: BigDecimal) = samples.map {
        val price = ars(BigDecimal(it.usd) * arsPerUsd, locale)
        ProductItem(it.id, it.title, price, "https://fakestoreapi.com/img/${it.image}")
    }

    /** The sample products priced with Balanz's rate, as [products] and [offline] show them. */
    fun items(locale: Locale): List<ProductItem> = items(locale, rate)

    /** The sample products priced with the reference rate, as [referenceRate] shows them. */
    fun referenceRateItems(locale: Locale): List<ProductItem> = items(locale, referenceRate)

    fun products(locale: Locale, selectedCategory: String? = null): CatalogUiState = CatalogUiState(
        selectedCategory = selectedCategory,
        categories = categories.map { CategoryChip(it, categoryLabel(it), isSelected = it == selectedCategory) },
        body = CatalogBody.Products,
        rateLine = RateLine.Live(ars(rate, locale), "Balanz", Age.Minutes(5), isOffline = false),
    )

    fun offline(locale: Locale): CatalogUiState =
        products(locale).copy(rateLine = RateLine.Live(ars(rate, locale), "Balanz", Age.Hours(3), isOffline = true))

    fun referenceRate(locale: Locale): CatalogUiState =
        products(locale).copy(rateLine = RateLine.Reference(ars(referenceRate, locale)))

    fun noResults(locale: Locale): CatalogUiState =
        products(locale, selectedCategory = "jewelery").copy(search = "backpack", body = CatalogBody.NoResults)

    val loading = CatalogUiState()

    val error = CatalogUiState(body = CatalogBody.Error(DataError.NO_CONNECTION))

    val empty = CatalogUiState(body = CatalogBody.EmptyCatalog)

    fun detail(locale: Locale): ProductDetailUiState.Content = ProductDetailUiState.Content(
        ProductDetail(
            id = 1,
            title = "Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops",
            priceText = ars(BigDecimal("109.95") * rate, locale),
            imageUrl = "https://fakestoreapi.com/img/81fPKd-2AYL._AC_SL1500_t.png",
            category = categoryLabel("men's clothing"),
            ratingText = String.format(locale, "%.1f", 3.9),
            ratingCount = 120,
            description = "Your perfect pack for everyday use and walks in the forest. Stash your laptop " +
                "(up to 15 inches) in the padded sleeve, your everyday",
        ),
    )
}

/** Fixed pages of [items], for previews and tests. */
@Composable
internal fun staticPages(items: List<ProductItem>): LazyPagingItems<ProductItem> =
    remember(items) { MutableStateFlow(PagingData.from(items)) }.collectAsLazyPagingItems()
