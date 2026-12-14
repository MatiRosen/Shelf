package com.rosenlabs.shelf.feature.cart.presentation.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.feature.cart.presentation.controls.CartControlsTestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class CartScreenTest {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<CartAction>()
    private var wentBack = false

    private fun show(state: CartUiState) {
        compose.setContent {
            ShelfTheme { CartScreen(state, onAction = { actions += it }, onBack = { wentBack = true }) }
        }
    }

    @Test
    fun `loading shows a progress message and no clear button`() {
        show(CartPreviewData.loading)

        compose.onNodeWithTag(CartTestTags.LOADING).assertIsDisplayed()
        compose.onNodeWithTag(CartTestTags.CLEAR_BUTTON).assertDoesNotExist()
    }

    @Test
    fun `an empty cart offers to browse the catalog`() {
        show(CartPreviewData.empty)

        compose.onNodeWithTag(CartTestTags.EMPTY).assertIsDisplayed()
        compose.onNodeWithTag(CartTestTags.CLEAR_BUTTON).assertDoesNotExist()
        compose.onNodeWithTag(CartTestTags.BROWSE_BUTTON).performClick()
        compose.waitForIdle()
        assertTrue(wentBack)
    }

    @Test
    fun `shows each line with its prices, and the summary`() {
        val state = CartPreviewData.content(Locale.US)
        val content = state.body as CartBody.Content
        val first = content.lines.first() as CartLineItem.Available
        show(state)

        compose.onNodeWithTag(CartTestTags.unitPrice(first.productId), useUnmergedTree = true)
            .assertTextEquals("${first.unitPriceText} each")
        compose.onNodeWithTag(CartTestTags.subtotal(first.productId), useUnmergedTree = true)
            .assertTextEquals(first.subtotalText)
        compose.onNodeWithTag(CartTestTags.TOTAL).assertTextEquals(content.summary.totalText)
        compose.onNodeWithTag(CartTestTags.RATE).assertTextEquals("USD 1 = ARS\u00A01,641.00 · Balanz")
    }

    @Test
    fun `the stepper and the delete button send their actions`() {
        show(CartPreviewData.content(Locale.US))

        compose.onNodeWithTag(CartControlsTestTags.addOne(1)).performClick()
        compose.onNodeWithTag(CartControlsTestTags.removeOne(1)).performClick()
        compose.onNodeWithTag(CartTestTags.deleteButton(1)).performClick()
        compose.waitForIdle()

        assertEquals(listOf(CartAction.AddOne(1), CartAction.RemoveOne(1), CartAction.Delete(1)), actions)
    }

    @Test
    fun `adding is disabled at the most a cart takes`() {
        show(CartPreviewData.atMost(Locale.US))

        compose.onNodeWithTag(CartControlsTestTags.addOne(1)).assertIsNotEnabled()
    }

    @Test
    fun `an unavailable line says so and can only be deleted`() {
        show(CartPreviewData.withUnavailable(Locale.US))

        compose.onNodeWithTag(CartTestTags.UNAVAILABLE_NOTICE)
            .assertTextEquals("1 product in your cart is no longer available.")
        compose.onNodeWithTag(CartTestTags.LINES).performScrollToKey(3)
        compose.onNodeWithTag(CartTestTags.unavailable(3), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(CartControlsTestTags.addOne(3)).assertDoesNotExist()
        compose.onNodeWithTag(CartTestTags.deleteButton(3)).assertIsDisplayed()
    }

    @Test
    fun `clear asks for a confirmation`() {
        show(CartPreviewData.clearDialog(Locale.US))

        compose.onNodeWithTag(CartTestTags.CLEAR_DIALOG).assertIsDisplayed()
        compose.onNodeWithTag(CartTestTags.CLEAR_CANCEL).performClick()
        compose.onNodeWithTag(CartTestTags.CLEAR_CONFIRM).performClick()
        compose.waitForIdle()

        assertEquals(listOf(CartAction.ClearDismissed, CartAction.ClearConfirmed), actions)
    }

    @Test
    fun `the clear button asks to clear`() {
        show(CartPreviewData.content(Locale.US))

        compose.onNodeWithTag(CartTestTags.CLEAR_BUTTON).performClick()
        compose.waitForIdle()

        assertEquals(listOf(CartAction.ClearRequested), actions)
    }

    @Test
    fun `the undo snackbar leaves the total and Buy free`() = assertSnackbarLeavesTheSummaryFree()

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
    fun `on a tablet the undo snackbar leaves the summary panel free`() = assertSnackbarLeavesTheSummaryFree()

    /** The snackbar shows over the lines, above or beside the summary, so the total stays in sight and Buy works. */
    private fun assertSnackbarLeavesTheSummaryFree() {
        show(CartPreviewData.content(Locale.US).copy(message = CartMessage.Deleted("Backpack")))

        val snackbar = compose.onNodeWithTag(CartTestTags.SNACKBAR)
            .assert(hasAnyDescendant(hasText("Backpack left the cart")))
            .getUnclippedBoundsInRoot()
        val summary = compose.onNodeWithTag(CartTestTags.SUMMARY).getUnclippedBoundsInRoot()
        val overlaps = snackbar.left < summary.right && summary.left < snackbar.right &&
            snackbar.top < summary.bottom && summary.top < snackbar.bottom
        assertFalse("the snackbar $snackbar covers the summary $summary", overlaps)

        compose.onNodeWithTag(CartTestTags.CHECKOUT_BUTTON).performClick()
        compose.waitForIdle()
        assertTrue("Buy took no tap", CartAction.Checkout in actions)
    }

    @Test
    fun `when the last line goes, its undo stays on the screen and still undoes`() {
        val deleted = CartMessage.Deleted("Backpack")
        var state by mutableStateOf(CartPreviewData.content(Locale.US).copy(message = deleted))
        compose.setContent { ShelfTheme { CartScreen(state, onAction = { actions += it }, onBack = {}) } }
        compose.onNodeWithTag(CartTestTags.SNACKBAR).assert(hasAnyDescendant(hasText("Backpack left the cart")))

        // The lines and their snackbar host leave; the message the ViewModel still holds stays the same.
        state = CartPreviewData.empty.copy(message = deleted)
        compose.waitForIdle()

        compose.onNodeWithTag(CartTestTags.SNACKBAR).assert(hasAnyDescendant(hasText("Backpack left the cart")))
        compose.onNode(hasAnyAncestor(hasTestTag(CartTestTags.SNACKBAR)) and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(listOf(CartAction.Undo), actions)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7) // A line fits above the snackbar, as on a phone.
    fun `in a long cart, the last line scrolls out from under the undo snackbar`() {
        val content = CartPreviewData.content(Locale.US).body as CartBody.Content
        val line = content.lines.first() as CartLineItem.Available
        val lines = (1..LONG_CART).map { id -> line.copy(productId = id, title = "Product $id") }
        show(CartUiState(body = content.copy(lines = lines), message = CartMessage.Deleted("Backpack")))

        // To the end of the list, as far as it scrolls.
        compose.onNodeWithTag(CartTestTags.LINES).performScrollToKey(LONG_CART).performTouchInput { swipeUp() }

        val snackbar = compose.onNodeWithTag(CartTestTags.SNACKBAR)
            .assert(hasAnyDescendant(hasText("Backpack left the cart")))
            .getUnclippedBoundsInRoot()
        val last = compose.onNodeWithTag(CartTestTags.line(LONG_CART)).getUnclippedBoundsInRoot()
        assertTrue("the last line $last ends under the snackbar $snackbar", last.bottom <= snackbar.top)
    }

    @Test
    fun `a removed product can be put back from the snackbar`() {
        show(CartPreviewData.content(Locale.US).copy(message = CartMessage.Deleted("Backpack")))

        compose.onNodeWithTag(CartTestTags.SNACKBAR).assert(hasAnyDescendant(hasText("Backpack left the cart")))
        compose.onNode(hasAnyAncestor(hasTestTag(CartTestTags.SNACKBAR)) and hasClickAction()).performClick()
        compose.waitForIdle()

        assertEquals(listOf(CartAction.Undo), actions)
    }

    @Test
    fun `a message is marked as shown when its snackbar goes away`() {
        show(CartPreviewData.content(Locale.US).copy(message = CartMessage.WriteFailed))
        compose.onNodeWithTag(CartTestTags.SNACKBAR).assert(hasAnyDescendant(hasText("Couldn't update the cart")))

        compose.mainClock.advanceTimeBy(SNACKBAR_GONE_MILLIS)
        compose.waitForIdle()

        assertEquals(listOf(CartAction.MessageShown), actions)
    }

    @Test
    fun `buying says it arrives in the next version`() {
        show(CartPreviewData.content(Locale.US))

        compose.onNodeWithTag(CartTestTags.CHECKOUT_BUTTON).assertIsEnabled().performClick()
        compose.waitForIdle()

        assertEquals(listOf(CartAction.Checkout), actions)
    }

    @Test
    fun `on a phone the summary is under the lines`() {
        show(CartPreviewData.content(Locale.US))

        val lines = compose.onNodeWithTag(CartTestTags.LINES).getUnclippedBoundsInRoot()
        val summary = compose.onNodeWithTag(CartTestTags.SUMMARY).getUnclippedBoundsInRoot()
        assertTrue(summary.top >= lines.bottom)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
    fun `on a tablet the summary is beside the lines`() {
        show(CartPreviewData.content(Locale.US))

        val lines = compose.onNodeWithTag(CartTestTags.LINES).getUnclippedBoundsInRoot()
        val summary = compose.onNodeWithTag(CartTestTags.SUMMARY).getUnclippedBoundsInRoot()
        assertTrue(summary.left >= lines.right)
    }

    @Test
    fun `on a phone the total sits under its label`() = assertTotalUnderItsLabel()

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
    fun `on a tablet the total sits under its label too`() = assertTotalUnderItsLabel()

    /** The summary reads the same on every size: the label, then the total under it, both from the start edge. */
    private fun assertTotalUnderItsLabel() {
        show(CartPreviewData.content(Locale.US))

        val label = compose.onNodeWithTag(CartTestTags.UNITS).assertTextEquals("Total (4 units)")
            .getUnclippedBoundsInRoot()
        val total = compose.onNodeWithTag(CartTestTags.TOTAL).getUnclippedBoundsInRoot()
        assertTrue("the total is not under its label", total.top >= label.bottom)
        assertEquals(label.left, total.left)
    }

    @Test
    @Config(qualifiers = "w600dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures the text with the real font, as a phone does.
    fun `at the narrowest window with a side panel, the steppers and the total keep their room`() {
        val state = CartPreviewData.content(Locale.US)
        show(state)

        (state.body as CartBody.Content).lines.forEach { line ->
            val card = compose.onNodeWithTag(CartTestTags.line(line.productId)).getUnclippedBoundsInRoot()
            listOf(CartControlsTestTags.removeOne(line.productId), CartControlsTestTags.addOne(line.productId))
                .forEach { tag ->
                    val button = compose.onNodeWithTag(tag).assertWidthIsAtLeast(STEPPER_BUTTON_SIZE)
                    assertTrue("$tag leaves its line", button.getUnclippedBoundsInRoot().right <= card.right)
                }
        }
        assertEquals(1, compose.onNodeWithTag(CartTestTags.TOTAL).lineCount())
        assertEquals(1, compose.onNodeWithTag(CartTestTags.UNITS).lineCount())
    }

    private companion object {
        /** The stepper's buttons on a phone, where they have room: Material's 40 dp, in a 48 dp touch target. */
        val STEPPER_BUTTON_SIZE = 40.dp

        /** Longer than a short snackbar stays (4 s). */
        const val SNACKBAR_GONE_MILLIS = 5_000L

        /** More lines than a phone shows at once. */
        const val LONG_CART = 8
    }

    private fun SemanticsNodeInteraction.lineCount(): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single().lineCount
    }
}
