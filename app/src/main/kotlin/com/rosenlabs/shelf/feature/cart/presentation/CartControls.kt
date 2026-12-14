package com.rosenlabs.shelf.feature.cart.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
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
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(CartControlsTestTags.CART_BUTTON).semantics { contentDescription = label },
    ) {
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
                Icon(painterResource(R.drawable.ic_cart), contentDescription = null)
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
}

/** How far the warning sits out of the icon's corner: inside the space the button leaves left of its icon. */
private val WARNING_OFFSET = 10.dp

/**
 * The product card's button: adds one unit. Its tonal container keeps it visible over the card's photo. Its badge says
 * how many are in the cart, and TalkBack hears the new count when it changes. Disabled at the most a cart takes.
 */
@Composable
fun AddToCartButton(productId: Int, inCart: ProductInCart, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.cart_add)
    val count = pluralStringResource(R.plurals.cart_in_cart, inCart.quantity, inCart.quantity)
    FilledTonalIconButton(
        onClick = onAdd,
        enabled = inCart.canAddOne,
        modifier = modifier.testTag(CartControlsTestTags.addButton(productId)).semantics {
            contentDescription = label
            if (inCart.quantity > 0) {
                stateDescription = count
                liveRegion = LiveRegionMode.Polite
            }
        },
    ) {
        BadgedBox(
            badge = {
                if (inCart.quantity > 0) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) { BadgeCount(inCart.quantity) }
                }
            },
        ) {
            Icon(painterResource(R.drawable.ic_add_shopping_cart), contentDescription = null)
        }
    }
}

/** A badge's number. TalkBack skips it: the button's label or state already says it. */
@Composable
private fun BadgeCount(count: Int) {
    Text(
        text = badgeText(count, stringResource(R.string.cart_badge_overflow)),
        modifier = Modifier.clearAndSetSemantics {},
    )
}

/** The product detail's control: "Add to cart" while the product is not in the cart, then a stepper. */
@Composable
fun ProductCartControl(
    productId: Int,
    inCart: ProductInCart,
    onAdd: () -> Unit,
    onRemoveOne: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (inCart.quantity == 0) {
        Button(onClick = onAdd, modifier = modifier.testTag(CartControlsTestTags.detailAddButton(productId))) {
            Icon(painterResource(R.drawable.ic_add_shopping_cart), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.cart_add))
        }
    } else {
        QuantityStepper(productId, inCart.title, inCart.quantity, inCart.canAddOne, onAdd, onRemoveOne, modifier)
    }
}

/**
 * `− 2 +`: takes one unit out or adds one. The last unit out takes the product out of the cart. TalkBack hears the new
 * count, and each button names the product, because a cart holds many.
 */
@Composable
fun QuantityStepper(
    productId: Int,
    title: String,
    quantity: Int,
    canAddOne: Boolean,
    onAddOne: () -> Unit,
    onRemoveOne: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = pluralStringResource(R.plurals.cart_in_cart, quantity, quantity)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = onRemoveOne,
            modifier = Modifier.testTag(CartControlsTestTags.removeOne(productId)),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_remove),
                contentDescription = stringResource(R.string.cart_remove_one, title),
            )
        }
        Text(
            text = quantity.toString(),
            modifier = Modifier
                .widthIn(min = 40.dp)
                .testTag(CartControlsTestTags.quantity(productId))
                .semantics {
                    contentDescription = count
                    liveRegion = LiveRegionMode.Polite
                },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(
            onClick = onAddOne,
            enabled = canAddOne,
            modifier = Modifier.testTag(CartControlsTestTags.addOne(productId)),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.cart_add_one, title),
            )
        }
    }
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

@PreviewLightDark
@Composable
private fun AddToCartButtonPreview() {
    ShelfTheme {
        Row {
            AddToCartButton(1, ProductInCart.NONE, onAdd = {})
            AddToCartButton(1, ProductInCart(2, canAddOne = true, title = "Backpack"), onAdd = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun ProductCartControlPreview() {
    ShelfTheme {
        Row {
            ProductCartControl(1, ProductInCart.NONE, onAdd = {}, onRemoveOne = {})
            ProductCartControl(1, ProductInCart(2, canAddOne = true, title = "Backpack"), onAdd = {}, onRemoveOne = {})
        }
    }
}
