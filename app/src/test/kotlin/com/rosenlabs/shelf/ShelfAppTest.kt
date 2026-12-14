package com.rosenlabs.shelf

import androidx.activity.BackEventCompat
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.feature.cart.presentation.controls.CartControlsTestTags
import com.rosenlabs.shelf.feature.cart.presentation.screen.CartTestTags
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailTestTags
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The whole app, from Room to the screen, with the APIs answering from the fixtures of 2026-12-13. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ShelfAppTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val images = FakeImagesRule()

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun awaitTag(tag: String) =
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun searchBackpack() {
        awaitTag(CatalogTestTags.PRODUCT_GRID)
        compose.onNodeWithTag(CatalogTestTags.SEARCH_FIELD).performTextInput("fjallraven")
        awaitTag(CatalogTestTags.productItem(1))
    }

    @Test
    fun `opens on the catalog`() {
        compose.onNodeWithTag(ShelfAppTestTags.ROOT).assertExists()
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun `prices FakeStore's products with the best buy rate of the day`() {
        searchBackpack()

        // The card merges its children into one node, so the price is found in the unmerged tree.
        compose.onNodeWithTag(CatalogTestTags.productPrice(1), useUnmergedTree = true)
            .assertTextEquals("ARS 180,427.95")
    }

    @Test
    fun `opening a product shows its detail`() {
        searchBackpack()

        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()

        awaitTag(ProductDetailTestTags.TITLE)
        compose.onNodeWithTag(ProductDetailTestTags.TITLE)
            .assertTextEquals("Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops")
        compose.onNodeWithTag(ProductDetailTestTags.PRICE).assertTextEquals("ARS 180,427.95")
    }

    @Test
    fun `a product added from its card shows in the cart, priced`() {
        searchBackpack()

        compose.onNodeWithTag(CartControlsTestTags.addButton(1)).performScrollTo().performClick()
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).fetchSemanticsNode()
                .config.getOrNull(SemanticsProperties.ContentDescription) == listOf("Cart, 1 unit")
        }
        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).performClick()

        awaitTag(CartTestTags.TOTAL)
        compose.onNodeWithTag(CartTestTags.TOTAL).assertTextEquals("ARS 180,427.95")
    }

    @Test
    fun `the detail's stepper changes the cart`() {
        searchBackpack()
        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()

        awaitTag(CartControlsTestTags.detailAddButton(1))
        compose.onNodeWithTag(CartControlsTestTags.detailAddButton(1)).performScrollTo().performClick()
        awaitTag(CartControlsTestTags.addOne(1))
        compose.onNodeWithTag(CartControlsTestTags.addOne(1)).performScrollTo().performClick()

        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodesWithTag(CartControlsTestTags.quantity(1)).fetchSemanticsNodes()
                .any { it.config.getOrNull(SemanticsProperties.Text)?.joinToString() == "2" }
        }
    }

    @Test
    fun `an empty cart goes back to the catalog`() {
        awaitTag(CartControlsTestTags.CART_BUTTON)
        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).performClick()

        awaitTag(CartTestTags.BROWSE_BUTTON)
        compose.onNodeWithTag(CartTestTags.BROWSE_BUTTON).performClick()

        awaitTag(CatalogTestTags.SCREEN)
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun `a second back while the cart closes stays on the catalog`() {
        awaitTag(CartControlsTestTags.CART_BUTTON)
        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).performClick()
        awaitTag(CartTestTags.BACK_BUTTON)
        compose.waitForIdle() // The cart opens fully, so its first back is taken.

        // Two quick taps: the second lands before the screen has redrawn without the cart's back button.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(CartTestTags.BACK_BUTTON).performClick()
        compose.onNodeWithTag(CartTestTags.BACK_BUTTON).performClick()
        compose.mainClock.autoAdvance = true

        awaitTag(CatalogTestTags.SCREEN)
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun `closing the cart shows the catalog at once, with no transition`() {
        awaitTag(CartControlsTestTags.CART_BUTTON)
        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).performClick()
        awaitTag(CartTestTags.BACK_BUTTON)
        compose.waitForIdle()

        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(CartTestTags.BACK_BUTTON).performClick()
        repeat(FRAMES_TO_REDRAW) { compose.mainClock.advanceTimeByFrame() }

        compose.onNodeWithTag(CartTestTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun `a back gesture leaves the cart at its full size, with no animation`() {
        awaitTag(CartControlsTestTags.CART_BUTTON)
        compose.onNodeWithTag(CartControlsTestTags.CART_BUTTON).performClick()
        awaitTag(CartTestTags.BACK_BUTTON)
        compose.waitForIdle()
        val fullSize = compose.onNodeWithTag(CartTestTags.SCREEN).getUnclippedBoundsInRoot()

        // A predictive back gesture from the left edge, held halfway, as Android 14 and newer send it.
        val dispatcher = compose.activity.onBackPressedDispatcher
        compose.runOnUiThread {
            dispatcher.dispatchOnBackStarted(BackEventCompat(0f, GESTURE_Y, 0f, BackEventCompat.EDGE_LEFT))
            dispatcher.dispatchOnBackProgressed(BackEventCompat(GESTURE_X, GESTURE_Y, 0.5f, BackEventCompat.EDGE_LEFT))
        }
        compose.waitForIdle()

        // The gesture reached the navigation: the catalog is already composed under the cart.
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertExists()
        assertEquals(fullSize, compose.onNodeWithTag(CartTestTags.SCREEN).getUnclippedBoundsInRoot())

        compose.runOnUiThread { dispatcher.onBackPressed() }
        awaitTag(CatalogTestTags.SCREEN)
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L

        /** Where the finger is halfway through the back gesture, in pixels. */
        const val GESTURE_X = 160f
        const val GESTURE_Y = 400f

        /**
         * 160 ms: without a transition the catalog shows by the 2nd frame and the cart is gone by the 4th; the default
         * cross-fade keeps the cart for 700 ms.
         */
        const val FRAMES_TO_REDRAW = 10
    }
}
