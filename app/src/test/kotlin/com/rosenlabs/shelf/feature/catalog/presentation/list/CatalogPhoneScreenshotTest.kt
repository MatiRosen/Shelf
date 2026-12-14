package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.core.testing.ScreenshotTheme
import com.rosenlabs.shelf.core.testing.captureScreen
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import com.rosenlabs.shelf.feature.catalog.presentation.cartSlotsSample
import com.rosenlabs.shelf.feature.catalog.presentation.detail.ProductDetailScreen
import com.rosenlabs.shelf.feature.catalog.presentation.staticPages
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class CatalogPhoneScreenshotTest(private val theme: ScreenshotTheme) {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun applyTheme() = RuntimeEnvironment.setQualifiers(theme.qualifiers)

    @Test
    fun catalogList() {
        compose.setContent {
            ShelfTheme {
                CatalogScreen(
                    state = CatalogPreviewData.products(theme.locale),
                    products = staticPages(CatalogPreviewData.items(theme.locale)),
                    onAction = {},
                    onProductClick = {},
                    cartSlots = cartSlotsSample(),
                )
            }
        }
        compose.captureScreen("catalog_list_phone_${theme.suffix}")
    }

    @Test
    fun productDetail() {
        compose.setContent {
            ShelfTheme {
                ProductDetailScreen(
                    state = CatalogPreviewData.detail(theme.locale),
                    showBack = true,
                    onBack = {},
                    cartControl = cartSlotsSample(quantities = emptyMap()).detailControl,
                )
            }
        }
        compose.captureScreen("product_detail_phone_${theme.suffix}")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = ScreenshotTheme.entries.map { arrayOf<Any>(it) }
    }
}
