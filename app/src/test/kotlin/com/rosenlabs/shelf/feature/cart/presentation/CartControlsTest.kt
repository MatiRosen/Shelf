package com.rosenlabs.shelf.feature.cart.presentation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class CartControlsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the cart button has no badge while the cart is empty`() {
        compose.setContent { ShelfTheme { CartButton(units = 0, unavailableCount = 0, onClick = {}) } }

        compose.onNodeWithTag(CartControlsTestTags.CART_BADGE, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).assertContentDescriptionEquals("Cart, 0 units")
    }

    @Test
    fun `the cart button counts the units`() {
        compose.setContent { ShelfTheme { CartButton(units = 3, unavailableCount = 0, onClick = {}) } }

        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).assertContentDescriptionEquals("Cart, 3 units")
        compose.onNodeWithTag(CartControlsTestTags.CART_BADGE, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(CartControlsTestTags.CART_WARNING, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `the cart button warns about unavailable products, and opens the cart`() {
        var opened = false
        compose.setContent { ShelfTheme { CartButton(units = 3, unavailableCount = 1, onClick = { opened = true }) } }

        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON)
            .assertContentDescriptionEquals("Cart, 3 units, 1 product unavailable")
            .performClick()
        compose.onNodeWithTag(CartControlsTestTags.CART_WARNING, useUnmergedTree = true).assertIsDisplayed()
        compose.waitForIdle()
        assertTrue(opened)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures the badge's text with the real font, as a phone does.
    fun `at the end of a top bar, the cart button's count and warning stay on the screen`() {
        compose.setContent {
            ShelfTheme {
                TopAppBar(title = {}, actions = { CartButton(units = 120, unavailableCount = 1, onClick = {}) })
            }
        }

        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        val badge = compose.onNodeWithTag(CartControlsTestTags.CART_BADGE, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val warning = compose.onNodeWithTag(CartControlsTestTags.CART_WARNING, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("the count ends at ${badge.right}, past ${screen.right}", badge.right <= screen.right)
        assertTrue("the warning ends at ${warning.right}, past ${screen.right}", warning.right <= screen.right)
    }

    @Test
    fun `the card's button adds one and says how many are in the cart`() {
        var added = 0
        compose.setContent {
            ShelfTheme { AddToCartButton(7, ProductInCart(2, canAddOne = true, title = "Bag"), onAdd = { added++ }) }
        }

        compose.onNodeWithTag(CartControlsTestTags.addButton(7))
            .assertContentDescriptionEquals("Add to cart")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2 in the cart"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
            .performClick()
        compose.waitForIdle()
        assertEquals(1, added)
    }

    @Test
    fun `the card's button is disabled at 99`() {
        compose.setContent {
            ShelfTheme { AddToCartButton(7, ProductInCart(99, canAddOne = false, title = "Bag"), onAdd = {}) }
        }

        compose.onNodeWithTag(CartControlsTestTags.addButton(7)).assertIsNotEnabled()
    }

    @Test
    fun `the detail offers add to cart, then a stepper`() {
        var inCart by mutableStateOf(ProductInCart.NONE)
        compose.setContent {
            ShelfTheme {
                ProductCartControl(
                    productId = 7,
                    inCart = inCart,
                    onAdd = { inCart = ProductInCart(inCart.quantity + 1, canAddOne = true, title = "Bag") },
                    onRemoveOne = {
                        inCart = if (inCart.quantity > 1) {
                            inCart.copy(quantity = inCart.quantity - 1)
                        } else {
                            ProductInCart.NONE
                        }
                    },
                )
            }
        }

        compose.onNodeWithTag(CartControlsTestTags.detailAddButton(7)).performClick()
        compose.onNodeWithTag(CartControlsTestTags.quantity(7)).assertContentDescriptionEquals("1 in the cart")
        compose.onNodeWithTag(CartControlsTestTags.addOne(7))
            .assertContentDescriptionEquals("Add one unit of Bag")
            .performClick()
        compose.onNodeWithTag(CartControlsTestTags.quantity(7)).assertTextEquals("2")
        compose.onNodeWithTag(CartControlsTestTags.removeOne(7))
            .assertContentDescriptionEquals("Remove one unit of Bag")
            .performClick()
            .performClick()
        compose.onNodeWithTag(CartControlsTestTags.detailAddButton(7)).assertIsDisplayed()
    }

    @Test
    fun `the stepper's buttons are at least 48 dp`() {
        compose.setContent {
            ShelfTheme { QuantityStepper(7, "Bag", 2, canAddOne = true, onAddOne = {}, onRemoveOne = {}) }
        }

        compose.onNodeWithTag(CartControlsTestTags.addOne(7)).assertTouchHeightIsEqualTo(48.dp)
        compose.onNodeWithTag(CartControlsTestTags.removeOne(7)).assertTouchHeightIsEqualTo(48.dp)
    }
}
