package com.rosenlabs.shelf.feature.catalog.presentation.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class ProductDetailScreenTest {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private var wentBack = false

    private fun show(state: ProductDetailUiState, showBack: Boolean = true) {
        compose.setContent {
            ShelfTheme { ProductDetailScreen(state = state, showBack = showBack, onBack = { wentBack = true }) }
        }
    }

    @Test
    fun `shows the product's title, price, category, rating and description`() {
        show(CatalogPreviewData.detail(Locale.US))

        compose.onNodeWithTag(ProductDetailTestTags.TITLE)
            .assertTextEquals("Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops")
        compose.onNodeWithTag(ProductDetailTestTags.PRICE).assertTextEquals("ARS 180,427.95")
        compose.onNodeWithTag(ProductDetailTestTags.CATEGORY).assertTextEquals("Men's clothing")
        compose.onNodeWithTag(ProductDetailTestTags.DESCRIPTION).performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `on a phone in landscape the photo sits beside the text, and the price shows without scrolling`() {
        RuntimeEnvironment.setQualifiers("+land")
        show(CatalogPreviewData.detail(Locale.US))

        val photo = compose.onNodeWithTag(ProductDetailTestTags.PHOTO).getBoundsInRoot()
        val price = compose.onNodeWithTag(ProductDetailTestTags.PRICE).assertIsDisplayed().getBoundsInRoot()

        assertTrue("the price starts after the photo", price.left >= photo.right)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `on a phone in portrait the photo sits above the title`() {
        show(CatalogPreviewData.detail(Locale.US))

        val photo = compose.onNodeWithTag(ProductDetailTestTags.PHOTO).getBoundsInRoot()
        val title = compose.onNodeWithTag(ProductDetailTestTags.TITLE).getBoundsInRoot()

        assertTrue("the title starts below the photo", title.top >= photo.bottom)
    }

    @Test
    fun `the rating reads as one node with the rate and the count`() {
        show(CatalogPreviewData.detail(Locale.US))

        compose.onNodeWithTag(ProductDetailTestTags.RATING)
            .assertTextContains("3.9 out of 5")
            .assertTextContains("120 ratings")
    }

    @Test
    fun `the back button goes back`() {
        show(CatalogPreviewData.detail(Locale.US))

        compose.onNodeWithTag(ProductDetailTestTags.BACK_BUTTON).performClick()

        assertTrue(wentBack)
    }

    @Test
    fun `beside the list there is no back button`() {
        show(CatalogPreviewData.detail(Locale.US), showBack = false)

        compose.onNodeWithTag(ProductDetailTestTags.BACK_BUTTON).assertDoesNotExist()
    }

    @Test
    fun `a removed product says it is not available`() {
        show(ProductDetailUiState.NotFound)

        compose.onNodeWithTag(ProductDetailTestTags.NOT_FOUND).assertIsDisplayed()
    }

    @Test
    fun `loading shows a progress message`() {
        show(ProductDetailUiState.Loading)

        compose.onNodeWithTag(ProductDetailTestTags.LOADING).assertIsDisplayed()
    }

    @Test
    fun `the detail shows the cart's control for its product`() {
        compose.setContent {
            ShelfTheme {
                ProductDetailScreen(
                    state = CatalogPreviewData.detail(Locale.US),
                    showBack = true,
                    onBack = {},
                    cartControl = { id -> Box(Modifier.size(48.dp).testTag(testDetailControl(id))) },
                )
            }
        }

        compose.onNodeWithTag(testDetailControl(1)).performScrollTo().assertIsDisplayed()
    }

    private companion object {
        /** The tag of the stand-in this test puts in the detail's cart slot. */
        fun testDetailControl(productId: Int) = "test_detail_control_$productId"
    }
}
