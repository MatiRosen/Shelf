package com.rosenlabs.shelf.feature.cart.presentation.screen

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.core.testing.ScreenshotTheme
import com.rosenlabs.shelf.core.testing.captureScreen
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The cart where its layout is most at risk: a phone in landscape, the narrowest side panel (a small phone in
 * landscape, or a tablet in split screen) and twice the font size.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class CartExtrasScreenshotTest {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private val theme = ScreenshotTheme.LIGHT_EN

    @Before
    fun applyTheme() = RuntimeEnvironment.setQualifiers(theme.qualifiers)

    @Test
    @Config(qualifiers = "+land")
    fun landscapePutsTheSummaryBesideTheLines() {
        compose.setContent {
            ShelfTheme { CartScreen(CartPreviewData.content(theme.locale), onAction = {}, onBack = {}) }
        }
        compose.captureScreen("cart_phone_landscape_${theme.suffix}")
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun aNarrowWindowLeavesTheLinesRoomBesideTheSummary() {
        compose.setContent {
            ShelfTheme { CartScreen(CartPreviewData.content(theme.locale), onAction = {}, onBack = {}) }
        }
        compose.captureScreen("cart_narrow_side_panel_${theme.suffix}")
    }

    @Test
    fun cartAtDoubleFontSize() {
        RuntimeEnvironment.setFontScale(2f)
        compose.setContent {
            ShelfTheme { CartScreen(CartPreviewData.content(theme.locale), onAction = {}, onBack = {}) }
        }
        compose.captureScreen("cart_phone_font_200_${theme.suffix}")
    }
}
