package com.rosenlabs.shelf.feature.cart.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.feature.cart.presentation.controls.CartControlsTestTags
import com.rosenlabs.shelf.feature.cart.presentation.controls.QuantityStepper
import com.rosenlabs.shelf.feature.cart.presentation.controls.stepperOnCardColors

/**
 * The lines with the screen's snackbar at their bottom: "Undo" shows over the list, never over the total or the buy
 * button. While it shows, the list ends that much higher, so its last line can scroll out from under it.
 */
@Composable
internal fun CartLinesWithSnackbar(
    content: CartBody.Content,
    snackbarHostState: SnackbarHostState,
    onAction: (CartAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var snackbarHeight by remember { mutableIntStateOf(0) }
    Box(modifier) {
        CartLines(
            content = content,
            onAction = onAction,
            modifier = Modifier.fillMaxSize(),
            bottomInset = with(LocalDensity.current) { snackbarHeight.toDp() },
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { snackbarHeight = it.height }
                .testTag(CartTestTags.SNACKBAR),
        )
    }
}

/** The cart's lines, with a notice on top while some product is no longer sold; [bottomInset] adds room at the end. */
@Composable
internal fun CartLines(
    content: CartBody.Content,
    onAction: (CartAction) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
) {
    LazyColumn(
        modifier = modifier.testTag(CartTestTags.LINES),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (content.unavailableCount > 0) {
            item(key = "unavailable_notice") { UnavailableNotice(content.unavailableCount) }
        }
        items(content.lines, key = { it.productId }) { line ->
            when (line) {
                is CartLineItem.Available -> AvailableLine(line, onAction)
                is CartLineItem.Unavailable -> UnavailableLine(line, onAction)
            }
        }
    }
}

/** Says how many products of the cart are no longer sold. TalkBack reads it when it appears. */
@Composable
private fun UnavailableNotice(count: Int, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = null)
            Text(
                text = pluralStringResource(R.plurals.cart_unavailable_notice, count, count),
                modifier = Modifier
                    .testTag(CartTestTags.UNAVAILABLE_NOTICE)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Photo, title, unit price, stepper and subtotal, and the delete button. */
@Composable
private fun AvailableLine(line: CartLineItem.Available, onAction: (CartAction) -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth().testTag(CartTestTags.line(line.productId))) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LinePhoto(line.imageUrl)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LineTitle(line.title)
                Text(
                    text = stringResource(R.string.cart_unit_price, line.unitPriceText),
                    modifier = Modifier.testTag(CartTestTags.unitPrice(line.productId)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    QuantityStepper(
                        tags = CartControlsTestTags.stepper(line.productId),
                        title = line.title,
                        quantity = line.quantity,
                        canAddOne = line.canAddOne,
                        onAddOne = { onAction(CartAction.AddOne(line.productId)) },
                        onRemoveOne = { onAction(CartAction.RemoveOne(line.productId)) },
                        buttonColors = stepperOnCardColors(),
                    )
                    Text(
                        text = line.subtotalText,
                        modifier = Modifier.testTag(CartTestTags.subtotal(line.productId)),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            DeleteButton(line.productId, line.title, onAction)
        }
    }
}

/** Greyed, with "No longer available" instead of a price: only the delete button works. */
@Composable
private fun UnavailableLine(
    line: CartLineItem.Unavailable,
    onAction: (CartAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier.fillMaxWidth().testTag(CartTestTags.line(line.productId))) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LinePhoto(line.imageUrl, Modifier.alpha(UNAVAILABLE_ALPHA))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LineTitle(line.title, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = stringResource(R.string.cart_unavailable),
                    modifier = Modifier.testTag(CartTestTags.unavailable(line.productId)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            DeleteButton(line.productId, line.title, onAction)
        }
    }
}

private const val UNAVAILABLE_ALPHA = 0.38f

@Composable
private fun LinePhoto(imageUrl: String, modifier: Modifier = Modifier) {
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        modifier = modifier
            .size(72.dp)
            .clip(MaterialTheme.shapes.small)
            .background(Color.White)
            .padding(6.dp),
        placeholder = painterResource(R.drawable.ic_image),
        error = painterResource(R.drawable.ic_image),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun LineTitle(title: String, color: Color = Color.Unspecified) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun DeleteButton(productId: Int, title: String, onAction: (CartAction) -> Unit) {
    IconButton(
        onClick = { onAction(CartAction.Delete(productId)) },
        modifier = Modifier.testTag(CartTestTags.deleteButton(productId)),
    ) {
        Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.cart_delete, title))
    }
}
