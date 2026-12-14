package com.rosenlabs.shelf.feature.cart.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.component.FullScreenMessage
import com.rosenlabs.shelf.core.designsystem.component.LoadingMessage
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import java.util.Locale

/**
 * The cart: its lines and what they cost. Stateless: `CartRoute` connects it to [CartViewModel]. Under 600 dp wide the
 * summary is fixed under the lines; from 600 dp it is a panel beside them, which keeps a phone in landscape usable.
 * The panel takes at most 40% of the width, so a window just past 600 dp still leaves each line room for its stepper.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(state: CartUiState, onAction: (CartAction) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    CartMessageEffect(state.message, snackbarHostState, onAction)
    Scaffold(
        modifier = modifier.testTag(CartTestTags.SCREEN),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cart_title), Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag(CartTestTags.BACK_BUTTON)) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cart_back))
                    }
                },
                actions = {
                    if (state.body is CartBody.Content) {
                        TextButton(
                            onClick = { onAction(CartAction.ClearRequested) },
                            modifier = Modifier.testTag(CartTestTags.CLEAR_BUTTON),
                        ) {
                            Text(stringResource(R.string.cart_clear))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.testTag(CartTestTags.SNACKBAR)) },
    ) { padding ->
        val bodyModifier = Modifier.padding(padding).fillMaxSize()
        when (val body = state.body) {
            CartBody.Loading -> LoadingMessage(
                text = stringResource(R.string.cart_loading),
                modifier = bodyModifier.testTag(CartTestTags.LOADING),
            )
            CartBody.Empty -> FullScreenMessage(
                text = stringResource(R.string.cart_empty),
                modifier = bodyModifier.testTag(CartTestTags.EMPTY),
                iconRes = R.drawable.ic_cart,
            ) {
                Button(onClick = onBack, modifier = Modifier.testTag(CartTestTags.BROWSE_BUTTON)) {
                    Text(stringResource(R.string.cart_browse))
                }
            }
            is CartBody.Content -> CartContent(body, onAction, bodyModifier)
        }
    }
    if (state.showsClearDialog) ClearCartDialog(onAction)
}

@Composable
private fun CartContent(content: CartBody.Content, onAction: (CartAction) -> Unit, modifier: Modifier = Modifier) {
    val isWide = currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
    if (isWide) {
        BoxWithConstraints(modifier) {
            val panelWidth = min(SUMMARY_PANEL_WIDTH, maxWidth * SUMMARY_PANEL_MAX_SHARE)
            Row(Modifier.fillMaxSize()) {
                CartLines(content, onAction, Modifier.weight(1f).fillMaxHeight())
                Surface(tonalElevation = 2.dp, modifier = Modifier.width(panelWidth).fillMaxHeight()) {
                    CartSummaryContent(
                        summary = content.summary,
                        onAction = onAction,
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                    )
                }
            }
        }
    } else {
        Column(modifier) {
            CartLines(content, onAction, Modifier.weight(1f).fillMaxWidth())
            Surface(tonalElevation = 2.dp, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                CartSummaryContent(content.summary, onAction, Modifier.padding(16.dp))
            }
        }
    }
}

private val SUMMARY_PANEL_WIDTH = 360.dp

/** The share of the window the summary panel takes at most: at 600 dp it leaves the lines 360 dp. */
private const val SUMMARY_PANEL_MAX_SHARE = 0.4f

/** Units, total, the rate that priced them and the buy button. In a narrow panel the total goes under its label. */
@Composable
private fun CartSummaryContent(summary: CartSummary, onAction: (CartAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.testTag(CartTestTags.SUMMARY), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.padding(end = 16.dp)) {
                Text(stringResource(R.string.cart_total), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = pluralStringResource(R.plurals.cart_units, summary.units, summary.units),
                    modifier = Modifier.testTag(CartTestTags.UNITS),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = summary.totalText,
                modifier = Modifier.testTag(CartTestTags.TOTAL),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = when (val rate = summary.rate) {
                is CartRateLine.Live -> stringResource(R.string.cart_rate_live, rate.rateText, rate.provider)
                is CartRateLine.Reference -> stringResource(R.string.cart_rate_reference, rate.rateText)
            },
            modifier = Modifier.testTag(CartTestTags.RATE),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { onAction(CartAction.Checkout) },
            modifier = Modifier.fillMaxWidth().testTag(CartTestTags.CHECKOUT_BUTTON),
        ) {
            Text(stringResource(R.string.cart_checkout))
        }
    }
}

@Composable
private fun ClearCartDialog(onAction: (CartAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(CartAction.ClearDismissed) },
        confirmButton = {
            TextButton(
                onClick = { onAction(CartAction.ClearConfirmed) },
                modifier = Modifier.testTag(CartTestTags.CLEAR_CONFIRM),
            ) {
                Text(stringResource(R.string.cart_clear_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onAction(CartAction.ClearDismissed) },
                modifier = Modifier.testTag(CartTestTags.CLEAR_CANCEL),
            ) {
                Text(stringResource(R.string.cart_clear_cancel))
            }
        },
        modifier = Modifier.testTag(CartTestTags.CLEAR_DIALOG),
        title = { Text(stringResource(R.string.cart_clear_title)) },
        text = { Text(stringResource(R.string.cart_clear_text)) },
    )
}

/**
 * Shows a message once, in a snackbar; a removal offers to undo it, for longer, so TalkBack users have time. The
 * message is marked as shown when the snackbar goes away, so a rotation while it is visible shows it again.
 */
@Composable
private fun CartMessageEffect(
    message: CartMessage?,
    snackbarHostState: SnackbarHostState,
    onAction: (CartAction) -> Unit,
) {
    val text = when (message) {
        is CartMessage.Deleted -> stringResource(R.string.cart_deleted, message.title)
        CartMessage.ComingSoon -> stringResource(R.string.cart_checkout_soon)
        CartMessage.WriteFailed -> stringResource(R.string.cart_write_failed)
        null -> null
    }
    val undo = stringResource(R.string.cart_undo)
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(message) {
        if (text == null) return@LaunchedEffect
        val canUndo = message is CartMessage.Deleted
        val result = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = undo.takeIf { canUndo },
            duration = if (canUndo) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        currentOnAction(if (result == SnackbarResult.ActionPerformed) CartAction.Undo else CartAction.MessageShown)
    }
}

@PreviewLightDark
@PreviewScreenSizes
@Composable
private fun CartScreenPreview() {
    ShelfTheme { CartScreen(CartPreviewData.withUnavailable(Locale.US), onAction = {}, onBack = {}) }
}

@Preview(locale = "es")
@Composable
private fun CartScreenSpanishPreview() {
    ShelfTheme { CartScreen(CartPreviewData.content(Locale.forLanguageTag("es-AR")), onAction = {}, onBack = {}) }
}

@Preview
@Composable
private fun CartEmptyPreview() {
    ShelfTheme { CartScreen(CartPreviewData.empty, onAction = {}, onBack = {}) }
}

@Preview
@Composable
private fun CartClearDialogPreview() {
    ShelfTheme { CartScreen(CartPreviewData.clearDialog(Locale.US), onAction = {}, onBack = {}) }
}
