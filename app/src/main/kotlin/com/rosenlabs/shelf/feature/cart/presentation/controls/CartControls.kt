package com.rosenlabs.shelf.feature.cart.presentation.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme

/**
 * The product card's control, as wide as the card under its price: "Add" while the product is not in the cart, then a
 * `− 2 +` stepper of the same height, so the card keeps its size. The short label fits the narrowest card; TalkBack
 * hears "Add [title] to cart", so a list of cards' buttons tells them apart. Its buttons take the surface's color, like
 * [stepperOnCardColors]. When its tap swaps "Add" for the stepper or back, TalkBack moves along ([SwapFocus]).
 */
@Composable
fun CardCartControl(
    productId: Int,
    title: String,
    inCart: ProductInCart,
    onAdd: () -> Unit,
    onRemoveOne: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = rememberSwapFocus(form = inCart.quantity == 0)
    if (inCart.quantity == 0) {
        val label = stringResource(R.string.cart_add_named, title)
        FilledTonalButton(
            onClick = {
                focus.expectSwap()
                onAdd()
            },
            modifier = modifier
                .fillMaxWidth()
                .then(focus.target())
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
            onRemoveOne = {
                if (inCart.quantity == 1) focus.expectSwap()
                onRemoveOne()
            },
            modifier = modifier.fillMaxWidth(),
            buttonColors = stepperOnCardColors(),
            addOneModifier = focus.target(),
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

/**
 * The product detail's control: "Add to cart" while the product is not in the cart, then a stepper. When its tap swaps
 * one for the other, TalkBack moves along ([SwapFocus]).
 */
@Composable
fun ProductCartControl(
    productId: Int,
    inCart: ProductInCart,
    onAdd: () -> Unit,
    onRemoveOne: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = rememberSwapFocus(form = inCart.quantity == 0)
    if (inCart.quantity == 0) {
        Button(
            onClick = {
                focus.expectSwap()
                onAdd()
            },
            modifier = modifier.then(focus.target()).testTag(CartControlsTestTags.detailAddButton(productId)),
        ) {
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
            onRemoveOne = {
                if (inCart.quantity == 1) focus.expectSwap()
                onRemoveOne()
            },
            modifier = modifier,
            addOneModifier = focus.target(),
        )
    }
}

/**
 * `− 2 +`: takes one unit out or adds one. The last unit out takes the product out of the cart. TalkBack hears the new
 * count, and each button names the product, because a cart holds many. Given more width than it needs, the buttons go
 * to its ends. [addOneModifier] goes on the plus.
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
    addOneModifier: Modifier = Modifier,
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
            modifier = addOneModifier.testTag(tags.addOne),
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
private fun CardCartControlPreview() {
    ShelfTheme {
        Column(Modifier.width(136.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardCartControl(1, "Backpack", ProductInCart.NONE, onAdd = {}, onRemoveOne = {})
            CardCartControl(
                productId = 1,
                title = "Backpack",
                inCart = ProductInCart(2, canAddOne = true, title = "Backpack"),
                onAdd = {},
                onRemoveOne = {},
            )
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
