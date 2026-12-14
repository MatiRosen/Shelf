package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.paging.compose.LazyPagingItems
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.component.FullScreenMessage
import com.rosenlabs.shelf.core.designsystem.component.LoadingMessage
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogCartSlots
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import com.rosenlabs.shelf.feature.catalog.presentation.staticPages
import java.util.Locale

/**
 * The catalog: search, category chips, the dollar rate and the product grid, or a full-screen message while there is
 * nothing to show. Stateless: `CatalogRoute` connects it to [CatalogViewModel]. [selectedProductId] highlights the
 * product open in the detail pane on wide screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    state: CatalogUiState,
    products: LazyPagingItems<ProductItem>,
    onAction: (CatalogAction) -> Unit,
    onProductClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedProductId: Int? = null,
    cartSlots: CatalogCartSlots = CatalogCartSlots(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    RefreshErrorEffect(state.refreshError, snackbarHostState, onAction)
    Scaffold(
        modifier = modifier.testTag(CatalogTestTags.SCREEN),
        topBar = { CatalogTopBar(state, onAction, cartAction = cartSlots.topBarAction) },
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.testTag(CatalogTestTags.SNACKBAR)) },
    ) { padding ->
        val bodyModifier = Modifier.padding(padding).fillMaxSize()
        when (val body = state.body) {
            CatalogBody.Loading -> LoadingMessage(
                text = stringResource(R.string.catalog_loading),
                modifier = bodyModifier.testTag(CatalogTestTags.LOADING),
            )
            is CatalogBody.Error -> FullScreenMessage(
                text = stringResource(body.error.loadMessage),
                modifier = bodyModifier.testTag(CatalogTestTags.ERROR),
                iconRes = body.error.icon,
                isAlert = true,
            ) {
                Button(
                    onClick = { onAction(CatalogAction.Refresh) },
                    modifier = Modifier.testTag(CatalogTestTags.RETRY_BUTTON),
                ) {
                    Text(stringResource(R.string.catalog_retry))
                }
            }
            CatalogBody.EmptyCatalog -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onAction(CatalogAction.Refresh) },
                modifier = bodyModifier,
            ) {
                FullScreenMessage(
                    text = stringResource(R.string.catalog_empty),
                    modifier = Modifier.fillMaxSize().testTag(CatalogTestTags.EMPTY),
                    iconRes = R.drawable.ic_image,
                )
            }
            CatalogBody.NoResults, CatalogBody.Products -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onAction(CatalogAction.Refresh) },
                modifier = bodyModifier,
            ) {
                CatalogGrid(
                    state = state,
                    products = products,
                    onAction = onAction,
                    onProductClick = onProductClick,
                    modifier = Modifier.fillMaxSize(),
                    selectedProductId = selectedProductId,
                    cardCartControl = cartSlots.cardControl,
                )
            }
        }
    }
}

/** The title, the sort menu while there are products, and [cartAction], the cart button the app shell puts there. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogTopBar(
    state: CatalogUiState,
    onAction: (CatalogAction) -> Unit,
    cartAction: @Composable () -> Unit,
) {
    TopAppBar(
        title = { Text(stringResource(R.string.catalog_title), Modifier.semantics { heading() }) },
        actions = {
            if (state.body.showsProducts) {
                SortMenu(state.sort, onSortSelect = { onAction(CatalogAction.SortSelected(it)) })
            }
            cartAction()
        },
    )
}

/**
 * Shows a failed refresh once, in a snackbar with a retry. TalkBack announces snackbars. The error is marked as shown
 * when the snackbar goes away, so a rotation while it is visible shows it again instead of losing it.
 */
@Composable
private fun RefreshErrorEffect(
    error: DataError?,
    snackbarHostState: SnackbarHostState,
    onAction: (CatalogAction) -> Unit,
) {
    val message = error?.let { stringResource(it.refreshMessage) }
    val retry = stringResource(R.string.catalog_retry)
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(error) {
        if (message == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(message, actionLabel = retry, duration = SnackbarDuration.Long)
        currentOnAction(CatalogAction.RefreshErrorShown)
        if (result == SnackbarResult.ActionPerformed) currentOnAction(CatalogAction.Refresh)
    }
}

private val CatalogBody.showsProducts: Boolean
    get() = this == CatalogBody.Products || this == CatalogBody.NoResults

@get:StringRes
private val DataError.loadMessage: Int
    get() = when (this) {
        DataError.NO_CONNECTION -> R.string.catalog_error_no_connection
        DataError.UNEXPECTED -> R.string.catalog_error_unexpected
    }

@get:StringRes
private val DataError.refreshMessage: Int
    get() = when (this) {
        DataError.NO_CONNECTION -> R.string.catalog_refresh_failed_no_connection
        DataError.UNEXPECTED -> R.string.catalog_refresh_failed_unexpected
    }

@get:DrawableRes
private val DataError.icon: Int
    get() = when (this) {
        DataError.NO_CONNECTION -> R.drawable.ic_cloud_off
        DataError.UNEXPECTED -> R.drawable.ic_error
    }

@PreviewLightDark
@Composable
private fun CatalogScreenPreview() {
    ShelfTheme {
        CatalogScreen(
            state = CatalogPreviewData.products(Locale.US),
            products = staticPages(CatalogPreviewData.items(Locale.US)),
            onAction = {},
            onProductClick = {},
        )
    }
}

@Preview(locale = "es")
@Composable
private fun CatalogScreenSpanishPreview() {
    ShelfTheme {
        val locale = Locale.forLanguageTag("es-AR")
        CatalogScreen(
            state = CatalogPreviewData.offline(locale),
            products = staticPages(CatalogPreviewData.items(locale)),
            onAction = {},
            onProductClick = {},
        )
    }
}

@Preview
@Composable
private fun CatalogErrorPreview() {
    ShelfTheme { CatalogScreen(CatalogPreviewData.error, staticPages(emptyList()), onAction = {}, onProductClick = {}) }
}

@Preview
@Composable
private fun CatalogNoResultsPreview() {
    ShelfTheme {
        CatalogScreen(
            state = CatalogPreviewData.noResults(Locale.US),
            products = staticPages(emptyList()),
            onAction = {},
            onProductClick = {},
        )
    }
}
