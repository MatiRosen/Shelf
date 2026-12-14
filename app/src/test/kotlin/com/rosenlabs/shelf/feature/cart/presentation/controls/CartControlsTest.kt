package com.rosenlabs.shelf.feature.cart.presentation.controls

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeProvider
import android.view.accessibility.AccessibilityRecord
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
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
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.feature.cart.presentation.Cart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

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
    fun `with TalkBack on, the card's add hands TalkBack to the plus, and the last minus hands it back`() {
        talkBackOn()
        var inCart by mutableStateOf(ProductInCart.NONE)
        compose.setContent {
            ShelfTheme {
                CardCartControl(
                    productId = 7,
                    title = "Bag",
                    inCart = inCart,
                    onAdd = { inCart = ProductInCart(1, canAddOne = true, title = "Bag") },
                    onRemoveOne = { inCart = ProductInCart.NONE },
                )
            }
        }

        compose.onNodeWithTag(CartControlsTestTags.addButton(7)).performClick()
        assertTalkBackMovedTo(CartControlsTestTags.cardAddOne(7))

        compose.onNodeWithTag(CartControlsTestTags.cardRemoveOne(7)).performClick()
        assertTalkBackMovedTo(CartControlsTestTags.addButton(7))
    }

    @Test
    fun `with TalkBack on, the detail's add hands TalkBack to the plus, and the last minus hands it back`() {
        talkBackOn()
        var inCart by mutableStateOf(ProductInCart.NONE)
        compose.setContent {
            ShelfTheme {
                // As on the detail screen, which scrolls.
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ProductCartControl(
                        productId = 7,
                        inCart = inCart,
                        onAdd = { inCart = ProductInCart(1, canAddOne = true, title = "Bag") },
                        onRemoveOne = { inCart = ProductInCart.NONE },
                    )
                }
            }
        }

        compose.onNodeWithTag(CartControlsTestTags.detailAddButton(7)).performClick()
        assertTalkBackMovedTo(CartControlsTestTags.addOne(7))

        compose.onNodeWithTag(CartControlsTestTags.removeOne(7)).performClick()
        assertTalkBackMovedTo(CartControlsTestTags.detailAddButton(7))
    }

    @Test
    fun `with TalkBack on, a change made elsewhere does not move TalkBack`() {
        talkBackOn()
        var inCart by mutableStateOf(ProductInCart.NONE)
        compose.setContent {
            ShelfTheme { CardCartControl(7, "Bag", inCart, onAdd = {}, onRemoveOne = {}) }
        }

        inCart = ProductInCart(1, canAddOne = true, title = "Bag")
        letTimePass()

        compose.onNodeWithTag(CartControlsTestTags.cardAddOne(7)).assertIsNotFocused()
        assertEquals(emptyList<Int>(), nodesTalkBackWasMovedTo())
    }

    @Test
    fun `without TalkBack, adding takes no focus`() {
        touchExploration(enabled = false)
        var inCart by mutableStateOf(ProductInCart.NONE)
        compose.setContent {
            ShelfTheme {
                CardCartControl(
                    productId = 7,
                    title = "Bag",
                    inCart = inCart,
                    onAdd = { inCart = ProductInCart(1, canAddOne = true, title = "Bag") },
                    onRemoveOne = {},
                )
            }
        }

        compose.onNodeWithTag(CartControlsTestTags.addButton(7)).performClick()
        letTimePass()

        compose.onNodeWithTag(CartControlsTestTags.cardAddOne(7)).assertIsNotFocused()
    }

    @Test
    fun `with TalkBack on and a keyboard, the plus is one stop of the Tab key`() {
        talkBackOn()
        lateinit var inputMode: InputModeManager
        compose.setContent {
            inputMode = LocalInputModeManager.current
            ShelfTheme {
                Column {
                    CardCartControl(7, "Bag", ProductInCart(1, canAddOne = true, title = "Bag"), {}, {})
                    Button(onClick = {}, modifier = Modifier.testTag(NEXT)) { Text("Next") }
                }
            }
        }
        compose.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithTag(CartControlsTestTags.cardRemoveOne(7)).requestFocus()

        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.onNodeWithTag(CartControlsTestTags.cardAddOne(7)).assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.onNodeWithTag(NEXT).assertIsFocused()
    }

    private fun accessibility() = shadowOf(
        ApplicationProvider.getApplicationContext<Context>().getSystemService(AccessibilityManager::class.java),
    )

    /** TalkBack as the app sees it: a service that explores by touch, which Compose then sends its events to. */
    private fun talkBackOn() = with(accessibility()) {
        setEnabled(true)
        setTouchExplorationEnabled(true)
        setEnabledAccessibilityServiceList(listOf(AccessibilityServiceInfo()))
    }

    private fun touchExploration(enabled: Boolean) = accessibility().setTouchExplorationEnabled(enabled)

    /**
     * The Compose nodes the app told TalkBack took the input focus, with a `TYPE_VIEW_FOCUSED` event each. TalkBack
     * follows those. An event for the whole `ComposeView` (taking Android's focus) names no node, and moves nothing.
     */
    private fun nodesTalkBackWasMovedTo(): List<Int> = accessibility().sentAccessibilityEvents
        .filter { it.eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED }
        .map { it.sourceVirtualId() }
        .filter { it != AccessibilityNodeProvider.HOST_VIEW_ID }

    /**
     * Lets a second go by on both clocks, in steps: Compose's, which effects wait on, and the main looper's, which
     * Compose's accessibility events wait on. Neither moves on its own in a test.
     */
    private fun letTimePass() = repeat((TALKBACK_WAIT_MILLIS / TIME_STEP_MILLIS).toInt()) {
        compose.mainClock.advanceTimeBy(TIME_STEP_MILLIS)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(TIME_STEP_MILLIS))
    }

    /** Checks that the node with [tag] took the focus, and that the app told TalkBack so. */
    private fun assertTalkBackMovedTo(tag: String) {
        letTimePass()
        val node = compose.onNodeWithTag(tag).assertIsFocused().fetchSemanticsNode()
        assertTrue("TalkBack was not told that $tag took the focus", node.id in nodesTalkBackWasMovedTo())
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
        const val NEXT = "test_next"

        /** Longer than the app waits before it moves TalkBack, and than Compose's 100 ms between its events. */
        const val TALKBACK_WAIT_MILLIS = 1_000L
        const val TIME_STEP_MILLIS = 50L

        /** The narrowest card's inner width: 160 dp, less 12 dp of padding on each side. */
        val CARD_CONTENT_WIDTH = 136.dp
    }
}

/**
 * The Compose node an event comes from: Compose numbers its virtual views after its semantics nodes. No public getter
 * reads it, so this calls the hidden one; the virtual id is the source id's high 32 bits.
 */
private fun AccessibilityEvent.sourceVirtualId(): Int =
    (AccessibilityRecord::class.java.getMethod("getSourceNodeId").invoke(this) as Long).shr(32).toInt()
