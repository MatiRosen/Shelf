package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogCartSlots
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import com.rosenlabs.shelf.feature.catalog.presentation.cartSlotsSample
import com.rosenlabs.shelf.feature.catalog.presentation.staticPages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class CatalogScreenTest {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<CatalogAction>()
    private var openedProduct: Int? = null

    /** Shows [state] with [items] as its pages: they only show when the body is `Products`. */
    private fun show(
        state: CatalogUiState,
        items: List<ProductItem> = CatalogPreviewData.items(Locale.US),
        cartSlots: CatalogCartSlots = CatalogCartSlots(),
    ) {
        compose.setContent {
            ShelfTheme {
                CatalogScreen(
                    state = state,
                    products = staticPages(items),
                    onAction = { actions += it },
                    onProductClick = { openedProduct = it },
                    cartSlots = cartSlots,
                )
            }
        }
    }

    private val testSlots = CatalogCartSlots(
        topBarAction = { Box(Modifier.size(48.dp).testTag(TEST_CART_ACTION)) },
        cardControl = { id, _ -> Box(Modifier.size(48.dp).testTag(testCardControl(id))) },
    )

    @Test
    fun `the top bar shows the cart's action, even while the catalog loads`() {
        show(CatalogPreviewData.loading, cartSlots = testSlots)

        compose.onNodeWithTag(TEST_CART_ACTION).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures the text with the real font, as a phone does.
    fun `the cart's control leaves the whole width to the price, so a long price stays on one line`() {
        show(CatalogPreviewData.products(Locale.US), cartSlots = testSlots)

        // Product 5 costs ARS 1,140,495.00, the longest price of the samples.
        val price = compose.onNodeWithTag(CatalogTestTags.productPrice(5), useUnmergedTree = true)
        assertEquals(1, price.lineCount())
    }

    private fun SemanticsNodeInteraction.lineCount(): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single().lineCount
    }

    @Test
    fun `the cart's control sits under the price, not over the photo`() {
        show(CatalogPreviewData.products(Locale.US), cartSlots = testSlots)

        val price = compose.onNodeWithTag(CatalogTestTags.productPrice(1), useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val control = compose.onNodeWithTag(testCardControl(1), useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("the control starts at ${control.top}, above the price's end", control.top >= price.bottom)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7) // Two columns: products 1 and 2 share the first row.
    fun `a card keeps its height when its product is in the cart`() {
        show(CatalogPreviewData.products(Locale.US), cartSlots = cartSlotsSample(quantities = mapOf(1 to 2)))

        val inCart = compose.onNodeWithTag(CatalogTestTags.productItem(1)).getUnclippedBoundsInRoot()
        val notInCart = compose.onNodeWithTag(CatalogTestTags.productItem(2)).getUnclippedBoundsInRoot()
        assertEquals(notInCart.height, inCart.height)
    }

    @Test
    fun `each card shows the cart's control for its product`() {
        show(CatalogPreviewData.products(Locale.US), cartSlots = testSlots)

        compose.onNode(
            hasTestTag(testCardControl(1)) and hasAnyAncestor(hasTestTag(CatalogTestTags.productItem(1))),
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun `loading shows a progress message and no sort button`() {
        show(CatalogPreviewData.loading)

        compose.onNodeWithTag(CatalogTestTags.LOADING).assertIsDisplayed()
        compose.onNodeWithTag(CatalogTestTags.SORT_BUTTON).assertDoesNotExist()
    }

    @Test
    fun `the error offers a retry`() {
        show(CatalogPreviewData.error)

        compose.onNodeWithTag(CatalogTestTags.ERROR).assertIsDisplayed()
        compose.onNodeWithTag(CatalogTestTags.RETRY_BUTTON).performClick()

        assertEquals(listOf(CatalogAction.Refresh), actions)
    }

    @Test
    fun `an empty catalog says so`() {
        show(CatalogPreviewData.empty)

        compose.onNodeWithTag(CatalogTestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun `no results offers to clear the filters and keeps the search`() {
        show(CatalogPreviewData.noResults(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.SEARCH_FIELD).assertIsDisplayed()
        compose.onNodeWithTag(CatalogTestTags.CLEAR_FILTERS_BUTTON).performClick()

        assertEquals(listOf(CatalogAction.ClearFilters), actions)
    }

    @Test
    fun `a product shows its price in pesos, and a tap opens it`() {
        show(CatalogPreviewData.products(Locale.US))

        // The card merges its children into one node, so the price is found in the unmerged tree.
        compose.onNodeWithTag(CatalogTestTags.productPrice(1), useUnmergedTree = true)
            .assertTextEquals("ARS 180,427.95")
        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()

        assertEquals(1, openedProduct)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `with large text each product takes a whole row, so its price never breaks`() {
        RuntimeEnvironment.setFontScale(2f)
        show(CatalogPreviewData.products(Locale.US))

        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        val card = compose.onNodeWithTag(CatalogTestTags.productItem(1)).getUnclippedBoundsInRoot()
        assertTrue("card ${card.width} on a screen ${screen.width} wide", card.width > screen.width / 2)
    }

    @Test
    fun `a product card is one node with its title and price`() {
        show(CatalogPreviewData.products(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.productItem(1))
            .assert(hasClickAction())
            .assertTextContains("Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops")
            .assertTextContains("ARS 180,427.95")
    }

    @Test
    fun `typing sends the search`() {
        show(CatalogPreviewData.products(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.SEARCH_FIELD).performTextInput("bag")

        assertEquals(listOf(CatalogAction.SearchChanged("bag")), actions)
    }

    @Test
    fun `the clear button empties the search`() {
        show(CatalogPreviewData.products(Locale.US).copy(search = "bag"))

        compose.onNodeWithTag(CatalogTestTags.SEARCH_CLEAR).performClick()

        assertEquals(listOf(CatalogAction.SearchChanged("")), actions)
    }

    @Test
    fun `the chips select a category, or all of them`() {
        show(CatalogPreviewData.products(Locale.US, selectedCategory = "jewelery"))

        compose.onNodeWithTag(CatalogTestTags.category("electronics")).performClick()
        compose.onNodeWithTag(CatalogTestTags.CATEGORY_ALL).performClick()

        assertEquals(
            listOf(CatalogAction.CategorySelected("electronics"), CatalogAction.CategorySelected(null)),
            actions,
        )
    }

    @Test
    fun `the sort menu changes the order`() {
        show(CatalogPreviewData.products(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.SORT_BUTTON).performClick()
        compose.onNodeWithTag(CatalogTestTags.sort(ProductSort.PRICE_ASCENDING)).performClick()

        assertEquals(listOf(CatalogAction.SortSelected(ProductSort.PRICE_ASCENDING)), actions)
    }

    @Test
    fun `a failed refresh shows a snackbar whose action retries`() {
        show(CatalogPreviewData.products(Locale.US).copy(refreshError = DataError.NO_CONNECTION))

        compose.onNode(hasAnyAncestor(hasTestTag(CatalogTestTags.SNACKBAR)) and hasClickAction()).performClick()

        assertEquals(listOf(CatalogAction.RefreshErrorShown, CatalogAction.Refresh), actions)
    }

    @Test
    fun `the reference rate offers a retry`() {
        show(CatalogPreviewData.referenceRate(Locale.US), CatalogPreviewData.referenceRateItems(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.RATE_RETRY_BUTTON).performClick()

        assertEquals(listOf(CatalogAction.Refresh), actions)
    }

    @Test
    fun `pulling the products down refreshes them`() {
        show(CatalogPreviewData.products(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.PRODUCT_GRID).performTouchInput { swipeDown() }

        assertEquals(listOf(CatalogAction.Refresh), actions)
    }

    @Test
    fun `a cached rate after a failed connection shows it is offline and offers a retry`() {
        show(CatalogPreviewData.offline(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.RATE_OFFLINE_ICON).assertIsDisplayed()
        compose.onNodeWithTag(CatalogTestTags.RATE_RETRY_BUTTON).performClick()

        assertEquals(listOf(CatalogAction.Refresh), actions)
    }

    @Test
    fun `a live rate needs no retry`() {
        show(CatalogPreviewData.products(Locale.US))

        compose.onNodeWithTag(CatalogTestTags.RATE_LINE).assertIsDisplayed()
        compose.onNodeWithTag(CatalogTestTags.RATE_RETRY_BUTTON).assertDoesNotExist()
        compose.onNodeWithTag(CatalogTestTags.RATE_OFFLINE_ICON).assertDoesNotExist()
    }

    private companion object {
        /** Tags of the stand-ins this test puts in the cart's slots. */
        const val TEST_CART_ACTION = "test_cart_action"

        fun testCardControl(productId: Int) = "test_card_control_$productId"
    }
}
