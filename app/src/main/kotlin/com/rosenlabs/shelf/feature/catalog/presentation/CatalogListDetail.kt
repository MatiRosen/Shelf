package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * The catalog destination's layout: Material's list-detail pane scaffold. Narrow windows show one pane at a time
 * (the detail covers the list, back returns); wide windows show both. The navigator keeps the selected product id
 * across rotation and folding, and handles predictive back. Stateless apart from the navigator, which tests and
 * screenshots can pass with a history.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun CatalogListDetail(
    catalogState: CatalogUiState,
    detailState: ProductDetailUiState,
    onAction: (CatalogAction) -> Unit,
    onShowProduct: (Int) -> Unit,
    modifier: Modifier = Modifier,
    navigator: ThreePaneScaffoldNavigator<Int> = rememberListDetailPaneScaffoldNavigator<Int>(),
) {
    val scope = rememberCoroutineScope()
    val selectedId = navigator.currentDestination?.contentKey
    val currentOnShowProduct by rememberUpdatedState(onShowProduct)
    LaunchedEffect(selectedId) {
        if (selectedId != null) currentOnShowProduct(selectedId)
    }
    val listIsHidden = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Hidden
    NavigableListDetailPaneScaffold(
        navigator = navigator,
        modifier = modifier,
        listPane = {
            AnimatedPane {
                CatalogScreen(
                    state = catalogState,
                    onAction = onAction,
                    onProductClick = { id ->
                        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, id) }
                    },
                    selectedProductId = selectedId,
                )
            }
        },
        detailPane = {
            AnimatedPane {
                if (selectedId == null) {
                    FullScreenMessage(
                        text = stringResource(R.string.product_detail_nothing_selected),
                        modifier = Modifier.fillMaxSize().testTag(ProductDetailTestTags.NOTHING_SELECTED),
                        iconRes = R.drawable.ic_image,
                    )
                } else {
                    ProductDetailScreen(
                        state = detailState,
                        showBack = listIsHidden,
                        onBack = { scope.launch { navigator.navigateBack() } },
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@PreviewScreenSizes
@Composable
private fun CatalogListDetailPreview() {
    ShelfTheme {
        CatalogListDetail(
            catalogState = CatalogPreviewData.products(Locale.US),
            detailState = CatalogPreviewData.detail(Locale.US),
            onAction = {},
            onShowProduct = {},
        )
    }
}
