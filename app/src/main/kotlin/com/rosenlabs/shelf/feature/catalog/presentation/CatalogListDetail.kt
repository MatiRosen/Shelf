package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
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
import androidx.paging.compose.LazyPagingItems
import androidx.window.core.layout.WindowSizeClass.Companion.HEIGHT_DP_MEDIUM_LOWER_BOUND
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.component.FullScreenMessage
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailScreen
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailTestTags
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailUiState
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogAction
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogScreen
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogUiState
import com.rosenlabs.shelf.feature.catalog.presentation.list.ProductItem
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * The catalog destination's layout: Material's list-detail pane scaffold. Narrow and short windows show one pane at a
 * time (the detail covers the list, back returns); wide windows show both, as [catalogPaneDirective] decides. The
 * navigator keeps the selected product id across rotation and folding, and handles predictive back. Stateless apart
 * from the navigator, which tests and screenshots can pass with a history.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun CatalogListDetail(
    catalogState: CatalogUiState,
    products: LazyPagingItems<ProductItem>,
    detailState: ProductDetailUiState,
    onAction: (CatalogAction) -> Unit,
    onShowProduct: (Int) -> Unit,
    modifier: Modifier = Modifier,
    navigator: ThreePaneScaffoldNavigator<Int> = rememberCatalogNavigator(),
    cartSlots: CatalogCartSlots = CatalogCartSlots(),
) {
    val scope = rememberCoroutineScope()
    val selectedId = navigator.currentDestination?.contentKey
    val currentOnShowProduct by rememberUpdatedState(onShowProduct)
    LaunchedEffect(selectedId) {
        if (selectedId != null) currentOnShowProduct(selectedId)
    }
    val listIsHidden = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Hidden
    // The scaffold paints no background: the gap between the panes and the empty detail pane would show whatever is
    // behind it.
    Surface(modifier) {
        NavigableListDetailPaneScaffold(
            navigator = navigator,
            listPane = {
                AnimatedPane {
                    CatalogScreen(
                        state = catalogState,
                        products = products,
                        onAction = onAction,
                        onProductClick = { id ->
                            scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, id) }
                        },
                        selectedProductId = selectedId,
                        cartSlots = cartSlots,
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
                            cartControl = cartSlots.detailControl,
                        )
                    }
                }
            },
        )
    }
}

/** The catalog's list-detail navigator, laid out by [catalogPaneDirective] for the current window. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun rememberCatalogNavigator(
    initialDestinationHistory: List<ThreePaneScaffoldDestinationItem<Int>> =
        listOf(ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.List)),
): ThreePaneScaffoldNavigator<Int> = rememberListDetailPaneScaffoldNavigator(
    scaffoldDirective = catalogPaneDirective(currentWindowAdaptiveInfoV2()),
    initialDestinationHistory = initialDestinationHistory,
)

/**
 * Material's list-detail layout for [windowAdaptiveInfo], with two changes.
 *
 * A short window, under 480 dp tall like a phone in landscape, shows one pane at a time. Beside the detail, the list
 * pane is about 320 dp wide: the grid gets one column, and its square photo makes a card taller than the window, so
 * not one product would fit.
 *
 * The scaffold never moves the focus. By default it moves the focus into the pane it navigates to. Going back from the
 * detail on a phone, that lands on the search field, the one thing in the list a finger can focus, and opens the
 * keyboard. With a keyboard, the focus stays where the user put it. It cannot depend on the input mode: on a device
 * the first composition reports keyboard input, and the navigator keeps that first directive, because
 * [PaneScaffoldDirective.equals] ignores the focus flag.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun catalogPaneDirective(windowAdaptiveInfo: WindowAdaptiveInfo): PaneScaffoldDirective {
    val material = calculatePaneScaffoldDirective(windowAdaptiveInfo)
    val isShort = !windowAdaptiveInfo.windowSizeClass.isHeightAtLeastBreakpoint(HEIGHT_DP_MEDIUM_LOWER_BOUND)
    return material.withoutAutoFocus(maxHorizontalPartitions = if (isShort) 1 else material.maxHorizontalPartitions)
}

/**
 * This layout with [maxHorizontalPartitions], never moving the focus to the pane the scaffold navigates to. Not named
 * `copy`: the directive's own `copy` would win, and it keeps the focus flag.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun PaneScaffoldDirective.withoutAutoFocus(maxHorizontalPartitions: Int) = PaneScaffoldDirective(
    maxHorizontalPartitions = maxHorizontalPartitions,
    horizontalPartitionSpacerSize = horizontalPartitionSpacerSize,
    maxVerticalPartitions = maxVerticalPartitions,
    verticalPartitionSpacerSize = verticalPartitionSpacerSize,
    defaultPanePreferredWidth = defaultPanePreferredWidth,
    defaultPanePreferredHeight = defaultPanePreferredHeight,
    excludedBounds = excludedBounds,
    shouldAutoFocusCurrentDestination = false,
)

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@PreviewScreenSizes
@Composable
private fun CatalogListDetailPreview() {
    ShelfTheme {
        CatalogListDetail(
            catalogState = CatalogPreviewData.products(Locale.US),
            products = staticPages(CatalogPreviewData.items(Locale.US)),
            detailState = CatalogPreviewData.detail(Locale.US),
            onAction = {},
            onShowProduct = {},
        )
    }
}
