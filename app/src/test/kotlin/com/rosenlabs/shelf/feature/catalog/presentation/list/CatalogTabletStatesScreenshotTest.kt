package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.core.testing.ScreenshotTheme
import com.rosenlabs.shelf.core.testing.captureScreen
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogListDetail
import com.rosenlabs.shelf.feature.catalog.presentation.cartSlotsSample
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailUiState
import com.rosenlabs.shelf.feature.catalog.presentation.staticPages
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
class CatalogTabletStatesScreenshotTest(private val sample: CatalogStateSample) {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private val theme = ScreenshotTheme.DARK_EN

    @Test
    fun state() {
        RuntimeEnvironment.setQualifiers(theme.qualifiers)
        compose.setContent {
            ShelfTheme {
                CatalogListDetail(
                    catalogState = sample.state(theme.locale),
                    products = staticPages(sample.items(theme.locale)),
                    detailState = ProductDetailUiState.Loading,
                    onAction = {},
                    onShowProduct = {},
                    cartSlots = cartSlotsSample(quantities = emptyMap()),
                )
            }
        }
        compose.captureScreen("catalog_${sample.fileName}_tablet_${theme.suffix}")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun samples() = CatalogStateSample.entries.map { arrayOf<Any>(it) }
    }
}
