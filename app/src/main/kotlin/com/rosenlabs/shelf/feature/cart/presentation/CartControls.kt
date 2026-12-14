package com.rosenlabs.shelf.feature.cart.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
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
 * The product card's control, as wide as the card under its price: "Add" while the product is not in the cart, then a
 * `− 2 +` stepper of the same height, so the card keeps its size. The short label fits the narrowest card; TalkBack
 * hears "Add to cart". Its buttons take the surface's color, like [stepperOnCardColors].
 */
@Composable
fun CardCartControl(
    productId: Int,
    inCart: ProductInCart,
    onAdd: () -> Unit,
    onRemoveOne: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (inCart.quantity == 0) {
        val label = stringResource(R.string.cart_add)
        FilledTonalButton(
            onClick = onAdd,
            modifier = modifier
                .fillMaxWidth()
                .testTag(CartControlsTestTags.addButton(productId))
                .semantics { contentDescription = label },
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add_shopping_cart),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.cart_add_short))
        }
    } else {
        QuantityStepper(
            tags = CartControlsTestTags.cardStepper(productId),
            title = inCart.title,
            quantity = inCart.quantity,
            canAddOne = inCart.canAddOne,
            onAddOne = onAdd,
            onRemoveOne = onRemoveOne,
            modifier = modifier.fillMaxWidth(),
            buttonColors = stepperOnCardColors(),
        )
    }
}

/**
 * A stepper's buttons on a card: the surface's color stands out on any card, selected or not, where the tonal default
 * fades into it.
 */
@Composable
fun stepperOnCardColors(): IconButtonColors =
    IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surface)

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
        QuantityStepper(
            tags = CartControlsTestTags.stepper(productId),
            title = inCart.title,
            quantity = inCart.quantity,
            canAddOne = inCart.canAddOne,
            onAddOne = onAdd,
            onRemoveOne = onRemoveOne,
            modifier = modifier,
        )
    }
}

/**
 * `− 2 +`: takes one unit out or adds one. The last unit out takes the product out of the cart. TalkBack hears the new
 * count, and each button names the product, because a cart holds many. Given more width than it needs, the buttons go
 * to its ends.
 */
@Composable
fun QuantityStepper(
    tags: CartControlsTestTags.StepperTags,
    title: String,
    quantity: Int,
    canAddOne: Boolean,
    onAddOne: () -> Unit,
    onRemoveOne: () -> Unit,
    modifier: Modifier = Modifier,
    buttonColors: IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(),
) {
    val count = pluralStringResource(R.plurals.cart_in_cart, quantity, quantity)
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = onRemoveOne,
            modifier = Modifier.testTag(tags.removeOne),
            colors = buttonColors,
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
                .testTag(tags.quantity)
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
            modifier = Modifier.testTag(tags.addOne),
            colors = buttonColors,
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
private fun CardCartControlPreview() {
    ShelfTheme {
        Column(Modifier.width(136.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardCartControl(1, ProductInCart.NONE, onAdd = {}, onRemoveOne = {})
            CardCartControl(1, ProductInCart(2, canAddOne = true, title = "Backpack"), onAdd = {}, onRemoveOne = {})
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
