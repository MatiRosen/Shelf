package com.rosenlabs.shelf.feature.cart.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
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
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures the badge's text with the real font, as a phone does.
    fun `the button does not cut its badges, even at 99+`() {
        compose.setContent {
            ShelfTheme { Box(Modifier.padding(24.dp)) { CartButton(units = 120, unavailableCount = 1, onClick = {}) } }
        }

        for (tag in listOf(CartControlsTestTags.CART_BADGE, CartControlsTestTags.CART_WARNING)) {
            val badge = compose.onNodeWithTag(tag, useUnmergedTree = true)
            assertEquals("$tag is cut", badge.getUnclippedBoundsInRoot(), badge.getBoundsInRoot())
        }
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures the badge's text with the real font, as a phone does.
    fun `at the end of a top bar, the cart button's count and warning stay on the screen`() =
        assertBadgesFitAtTheEndOfATopBar()

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `at 130 percent font, the cart button's badges stay on the screen, apart`() =
        assertBadgesFitAtTheEndOfATopBar(fontScale = 1.3f)

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `at 200 percent font, the cart button's badges stay on the screen, apart`() =
        assertBadgesFitAtTheEndOfATopBar(fontScale = 2f)

    /** "99+" and the warning, on the top bar's last action: both on the screen, and neither over the other. */
    private fun assertBadgesFitAtTheEndOfATopBar(fontScale: Float = 1f) {
        RuntimeEnvironment.setFontScale(fontScale)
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
        val apart = badge.right <= warning.left || warning.right <= badge.left ||
            badge.bottom <= warning.top || warning.bottom <= badge.top
        assertTrue("the count $badge and the warning $warning overlap", apart)
    }

    @Test
    fun `the card offers add, then a stepper of the same height`() {
        var inCart by mutableStateOf(ProductInCart.NONE)
        compose.setContent {
            ShelfTheme {
                Box(Modifier.width(CARD_CONTENT_WIDTH).testTag(HOST)) {
                    CardCartControl(
                        productId = 7,
                        title = "Bag",
                        inCart = inCart,
                        onAdd = { inCart = ProductInCart(inCart.quantity + 1, canAddOne = true, title = "Bag") },
                        onRemoveOne = { inCart = ProductInCart.NONE },
                    )
                }
            }
        }
        val addHeight = compose.onNodeWithTag(HOST).getUnclippedBoundsInRoot().height

        // Each card's button names its product, so TalkBack's list of buttons tells them apart.
        compose.onNodeWithTag(CartControlsTestTags.addButton(7))
            .assertContentDescriptionEquals("Add Bag to cart")
            .performClick()

        compose.onNodeWithTag(CartControlsTestTags.cardQuantity(7))
            .assertContentDescriptionEquals("1 in the cart")
        compose.onNodeWithTag(CartControlsTestTags.cardAddOne(7)).assertContentDescriptionEquals("Add one unit of Bag")
        assertEquals(addHeight, compose.onNodeWithTag(HOST).getUnclippedBoundsInRoot().height)

        compose.onNodeWithTag(CartControlsTestTags.cardRemoveOne(7)).performClick()
        compose.onNodeWithTag(CartControlsTestTags.addButton(7)).assertIsDisplayed()
    }

    @Test
    fun `the card's stepper spans the card, and its plus is disabled at 99`() {
        compose.setContent {
            ShelfTheme {
                Box(Modifier.width(CARD_CONTENT_WIDTH).testTag(HOST)) {
                    CardCartControl(
                        productId = 7,
                        title = "Bag",
                        inCart = ProductInCart(99, canAddOne = false, title = "Bag"),
                        onAdd = {},
                        onRemoveOne = {},
                    )
                }
            }
        }

        val host = compose.onNodeWithTag(HOST).getUnclippedBoundsInRoot()
        val minus = compose.onNodeWithTag(CartControlsTestTags.cardRemoveOne(7)).getUnclippedBoundsInRoot()
        val plus = compose.onNodeWithTag(CartControlsTestTags.cardAddOne(7))
            .assertIsNotEnabled()
            .getUnclippedBoundsInRoot()
        assertTrue("the minus starts at ${minus.left}, not at the card's edge", minus.left - host.left < 8.dp)
        assertTrue("the plus ends at ${plus.right}, not at the card's edge", host.right - plus.right < 8.dp)
    }

    @Test
    @Config(qualifiers = "+es")
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures the text with the real font, as a phone does.
    fun `on the narrowest card the add label fits on one line, in Spanish`() {
        compose.setContent {
            ShelfTheme {
                Box(Modifier.width(CARD_CONTENT_WIDTH)) {
                    CardCartControl(7, "Bag", ProductInCart.NONE, onAdd = {}, onRemoveOne = {})
                }
            }
        }

        val label = compose.onNode(
            hasAnyAncestor(hasTestTag(CartControlsTestTags.addButton(7))) and
                SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        )
        val layouts = mutableListOf<TextLayoutResult>()
        label.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertEquals(1, layouts.single().lineCount)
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
            ShelfTheme {
                QuantityStepper(
                    tags = CartControlsTestTags.stepper(7),
                    title = "Bag",
                    quantity = 2,
                    canAddOne = true,
                    onAddOne = {},
                    onRemoveOne = {},
                )
            }
        }

        compose.onNodeWithTag(CartControlsTestTags.addOne(7)).assertTouchHeightIsEqualTo(48.dp)
        compose.onNodeWithTag(CartControlsTestTags.removeOne(7)).assertTouchHeightIsEqualTo(48.dp)
    }

    private companion object {
        const val HOST = "test_host"

        /** The narrowest card's inner width: 160 dp, less 12 dp of padding on each side. */
        val CARD_CONTENT_WIDTH = 136.dp
    }
}
