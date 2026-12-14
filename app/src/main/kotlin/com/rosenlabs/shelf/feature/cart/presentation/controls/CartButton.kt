package com.rosenlabs.shelf.feature.cart.presentation.controls

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme

/** A badge's text: the count, or [overflow] ("99+") past 99, so the badge keeps its size. */
fun badgeText(count: Int, overflow: String): String = if (count > MAX_BADGE_COUNT) overflow else count.toString()

private const val MAX_BADGE_COUNT = 99

/**
 * The cart button the app shell puts in the catalog's top bar. Its badge counts the units the user can buy, and a red
 * warning on the icon's other corner shows while some product in the cart is no longer available. TalkBack reads both
 * in the button's label.
 *
 * The badges sit over the button, not inside it: an icon button clips its content to its 40 dp circle, which cut "99+"
 * to "99". Both stay within the button's 48 dp, so at the end of a top bar they stay on the screen at any font size:
 * the count starts where Material puts it, [COUNT_START] before the icon's end, and moves toward the start as far as
 * it needs. The warning, in the button's bottom-start corner, stays clear of it. They take no taps, which reach the
 * button.
 */
@Composable
fun CartButton(units: Int, unavailableCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val unitsLabel = pluralStringResource(R.plurals.cart_open, units, units)
    val unavailableLabel = pluralStringResource(R.plurals.cart_open_unavailable, unavailableCount, unavailableCount)
    val label = if (unavailableCount > 0) {
        stringResource(R.string.cart_open_with_unavailable, unitsLabel, unavailableLabel)
    } else {
        unitsLabel
    }
    Layout(
        modifier = modifier,
        content = {
            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .layoutId(BUTTON)
                    .testTag(CartControlsTestTags.CART_BUTTON)
                    .semantics { contentDescription = label },
            ) {
                Icon(painterResource(R.drawable.ic_cart), contentDescription = null)
            }
            if (units > 0) {
                Badge(
                    modifier = Modifier.layoutId(COUNT).testTag(CartControlsTestTags.CART_BADGE),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    BadgeCount(units)
                }
            }
            if (unavailableCount > 0) {
                Badge(
                    modifier = Modifier.layoutId(WARNING).testTag(CartControlsTestTags.CART_WARNING),
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ) {
                    Icon(painterResource(R.drawable.ic_warning), contentDescription = null, Modifier.size(12.dp))
                }
            }
        },
    ) { measurables, constraints ->
        val button = measurables.first { it.layoutId == BUTTON }.measure(constraints)
        val count = measurables.firstOrNull { it.layoutId == COUNT }?.measure(Constraints())
        val warning = measurables.firstOrNull { it.layoutId == WARNING }?.measure(Constraints())
        val icon = ICON_SIZE.roundToPx()
        val iconStart = (button.width - icon) / 2
        val iconTop = (button.height - icon) / 2
        layout(button.width, button.height) {
            button.placeRelative(0, 0)
            count?.placeRelative(
                x = minOf(iconStart + icon - COUNT_START.roundToPx(), button.width - count.width),
                y = iconTop + COUNT_BOTTOM.roundToPx() - count.height,
            )
            warning?.placeRelative(x = 0, y = button.height - warning.height)
        }
    }
}

private const val BUTTON = "button"
private const val COUNT = "count"
private const val WARNING = "warning"

/** A Material icon's size: the cart icon inside the button. */
private val ICON_SIZE = 24.dp

/** Where Material starts a badge with text: this far before its icon's end. */
private val COUNT_START = 12.dp

/** Where the count ends, below the icon's top, whatever its height: above the warning. */
private val COUNT_BOTTOM = 14.dp

/** A badge's number. TalkBack skips it: the button's label or state already says it. */
@Composable
private fun BadgeCount(count: Int) {
    Text(
        text = badgeText(count, stringResource(R.string.cart_badge_overflow)),
        modifier = Modifier.clearAndSetSemantics {},
    )
}

@PreviewLightDark
@Composable
private fun CartButtonPreview() {
    ShelfTheme {
        Row {
            CartButton(units = 3, unavailableCount = 0, onClick = {})
            CartButton(units = 3, unavailableCount = 1, onClick = {})
            CartButton(units = 120, unavailableCount = 0, onClick = {})
        }
    }
}
