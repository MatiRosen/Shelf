package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailTestTags
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogTestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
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
                    products = staticPages(CatalogPreviewData.items(Locale.US)),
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
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `the search field stays without focus when the first composition reports keyboard input`() {
        // On a device the first composition reports keyboard input, even when a tap opened the app.
        val inputMode = FakeInputModeManager(InputMode.Keyboard)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides inputMode) {
                ShelfTheme {
                    CatalogListDetail(
                        catalogState = CatalogPreviewData.products(Locale.US),
                        products = staticPages(CatalogPreviewData.items(Locale.US)),
                        detailState = CatalogPreviewData.detail(Locale.US),
                        onAction = {},
                        onShowProduct = {},
                    )
                }
            }
        }
        inputMode.inputMode = InputMode.Touch

        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(ProductDetailTestTags.BACK_BUTTON).performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(CatalogTestTags.SEARCH_FIELD).assertIsNotFocused()
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `on a phone in landscape the detail replaces the list, and back returns to it`() {
        RuntimeEnvironment.setQualifiers("+land")
        show()
        compose.onNodeWithTag(ProductDetailTestTags.NOTHING_SELECTED).assertDoesNotExist()

        compose.onNodeWithTag(CatalogTestTags.productItem(1)).performClick()
        compose.waitForIdle() // The navigation and the selection effect run on the test clock.

        assertEquals(listOf(1), shown)
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithTag(ProductDetailTestTags.BACK_BUTTON).performClick()
        compose.onNodeWithTag(CatalogTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun `a short window, a phone in landscape, shows one pane at a time`() {
        val phoneInLandscape = window(widthDp = 964f, heightDp = 434f)

        assertEquals(1, catalogPaneDirective(phoneInLandscape).maxHorizontalPartitions)
    }

    @Test
    fun `a tall window keeps Material's layout, side by side on a tablet in landscape`() {
        val tabletInLandscape = window(widthDp = 1280f, heightDp = 800f)

        val directive = catalogPaneDirective(tabletInLandscape)

        assertTrue(directive.maxHorizontalPartitions > 1)
        // equals compares every layout value and leaves the focus flag out.
        assertEquals(calculatePaneScaffoldDirective(tabletInLandscape), directive)
    }

    @Test
    fun `the catalog's scaffold never moves the focus`() {
        listOf(window(widthDp = 964f, heightDp = 434f), window(widthDp = 1280f, heightDp = 800f)).forEach {
            assertFalse(catalogPaneDirective(it).shouldAutoFocusCurrentDestination)
        }
    }

    private fun window(widthDp: Float, heightDp: Float) =
        WindowAdaptiveInfo(WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(widthDp, heightDp), Posture())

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

/** An input mode the test sets, as Compose's own manager does when the device changes between touch and keys. */
private class FakeInputModeManager(initial: InputMode) : InputModeManager {
    override var inputMode by mutableStateOf(initial)

    @ExperimentalComposeUiApi
    override fun requestInputMode(inputMode: InputMode): Boolean {
        this.inputMode = inputMode
        return true
    }
}
