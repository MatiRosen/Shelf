package com.rosenlabs.shelf.feature.cart.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme

/** A badge's text: the count, or [overflow] ("99+") past 99, so the badge keeps its size. */
fun badgeText(count: Int, overflow: String): String = if (count > MAX_BADGE_COUNT) overflow else count.toString()

private const val MAX_BADGE_COUNT = 99

/**
 * The cart button the app shell puts in the catalog's top bar. Its badge counts the units the user can buy, and a red
 * warning on its other corner shows while some product in the cart is no longer available. Apart, they never widen the
 * badge past the screen's edge. TalkBack reads both in the button's label.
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
    Box(modifier, contentAlignment = Alignment.Center) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(CartControlsTestTags.CART_BUTTON).semantics { contentDescription = label },
        ) {
            Icon(painterResource(R.drawable.ic_cart), contentDescription = null)
        }
        CartBadges(units, unavailableCount)
    }
}

/**
 * The cart button's badges, over its icon but outside the button: an icon button clips its content to its 40 dp
 * circle, which cut "99+" to "99". They take no taps, which reach the button under them.
 */
@Composable
private fun CartBadges(units: Int, unavailableCount: Int) {
    Box {
        BadgedBox(
            badge = {
                if (units > 0) {
                    Badge(
                        modifier = Modifier.testTag(CartControlsTestTags.CART_BADGE),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        BadgeCount(units)
                    }
                }
            },
        ) {
            // Holds the icon's place, so the badges sit on its corners.
            Spacer(Modifier.size(ICON_SIZE))
        }
        if (unavailableCount > 0) {
            Badge(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = -WARNING_OFFSET, y = -WARNING_OFFSET / 2)
                    .testTag(CartControlsTestTags.CART_WARNING),
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ) {
                Icon(painterResource(R.drawable.ic_warning), contentDescription = null, Modifier.size(12.dp))
            }
        }
    }
}

/** A Material icon's size: the cart icon inside the button. */
private val ICON_SIZE = 24.dp

/** How far the warning sits out of the icon's corner: inside the space the button leaves left of its icon. */
private val WARNING_OFFSET = 10.dp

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
