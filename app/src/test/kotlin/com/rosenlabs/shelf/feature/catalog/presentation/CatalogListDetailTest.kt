package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@RunWith(AndroidJUnit4::class)
class CatalogListDetailTest {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private val shown = mutableListOf<Int>()

    private fun show() {
        compose.setContent {
            ShelfTheme {
                CatalogListDetail(
                    catalogState = CatalogPreviewData.products(Locale.US),
                    detailState = CatalogPreviewData.detail(Locale.US),
                    onAction = {},
                    onShowProduct = { shown += it },
                )
            }
        }
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `on a phone the detail replaces the list, and back returns to it`() {
        show()
        compose.onNodeWithTag(ProductDetailTestTags.SCREEN).assertDoesNotExist()

        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()
        compose.waitForIdle() // The navigation and the selection effect run on the test clock.

        assertEquals(listOf(1), shown)
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithTag(ProductDetailTestTags.BACK_BUTTON).performClick()
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `on a phone, going back from the detail leaves the search field without focus`() {
        show()
        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(ProductDetailTestTags.BACK_BUTTON).performClick()
        compose.waitForIdle() // The scaffold moves the focus on the test clock.

        // A focused search field opens the keyboard, which nobody asked for.
        compose.onNodeWithTag(CatalogTestTags.SEARCH_FIELD).assertIsNotFocused()
    }

    @Test
    fun `the focus follows the navigation only with a keyboard, and the layout stays the same`() {
        val directive = PaneScaffoldDirective.Default

        assertFalse(directive.withAutoFocusFor(InputMode.Touch).shouldAutoFocusCurrentDestination)
        assertTrue(directive.withAutoFocusFor(InputMode.Keyboard).shouldAutoFocusCurrentDestination)
        // equals compares every layout value and leaves the focus flag out.
        assertEquals(directive, directive.withAutoFocusFor(InputMode.Touch))
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
    fun `on a tablet the detail sits beside the list`() {
        show()
        compose.onNodeWithTag(ProductDetailTestTags.NOTHING_SELECTED).assertIsDisplayed()

        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()
        compose.waitForIdle() // The navigation and the selection effect run on the test clock.

        assertEquals(listOf(1), shown)
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
        compose.onNodeWithTag(ProductDetailTestTags.CONTENT).assertIsDisplayed()
        compose.onNodeWithTag(ProductDetailTestTags.BACK_BUTTON).assertDoesNotExist()
    }
}
