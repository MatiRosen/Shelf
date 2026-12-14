package com.rosenlabs.shelf.feature.cart.presentation.screen

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.core.testing.ScreenshotTheme
import com.rosenlabs.shelf.core.testing.captureScreen
import com.rosenlabs.shelf.core.testing.captureScreenWithDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Each of the cart's states on a phone (light, Spanish) and a tablet (dark, English). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CartStatesScreenshotTest(private val sample: CartStateSample) {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private fun capture(device: String, theme: ScreenshotTheme) {
        RuntimeEnvironment.setQualifiers(theme.qualifiers)
        compose.setContent { ShelfTheme { CartScreen(sample.state(theme.locale), onAction = {}, onBack = {}) } }
        val name = "cart_${sample.fileName}_${device}_${theme.suffix}"
        if (sample.opensDialog) compose.captureScreenWithDialog(name) else compose.captureScreen(name)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun phone() = capture("phone", ScreenshotTheme.LIGHT_ES)

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
    fun tablet() = capture("tablet", ScreenshotTheme.DARK_EN)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun samples() = CartStateSample.entries.map { arrayOf<Any>(it) }
    }
}
