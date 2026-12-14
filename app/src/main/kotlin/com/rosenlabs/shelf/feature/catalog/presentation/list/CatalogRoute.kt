package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogCartSlots
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogListDetail
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailViewModel

/**
 * Connects the list-detail layout to its two ViewModels. It tells them the app's language, so prices follow a
 * language change while the ViewModels survive it. [cartSlots] are what the app shell puts in it for the cart.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun CatalogRoute(
    modifier: Modifier = Modifier,
    cartSlots: CatalogCartSlots = CatalogCartSlots(),
    catalogViewModel: CatalogViewModel = hiltViewModel(),
    productDetailViewModel: ProductDetailViewModel = hiltViewModel(),
) {
    val locale = LocalConfiguration.current.locales[0]
    LaunchedEffect(locale) {
        catalogViewModel.onLocaleChanged(locale)
        productDetailViewModel.onLocaleChanged(locale)
    }
    val catalogState by catalogViewModel.uiState.collectAsStateWithLifecycle()
    val products = catalogViewModel.products.collectAsLazyPagingItems()
    val detailState by productDetailViewModel.uiState.collectAsStateWithLifecycle()
    CatalogListDetail(
        catalogState = catalogState,
        products = products,
        detailState = detailState,
        onAction = catalogViewModel::onAction,
        onShowProduct = productDetailViewModel::show,
        modifier = modifier,
        cartSlots = cartSlots,
    )
}
