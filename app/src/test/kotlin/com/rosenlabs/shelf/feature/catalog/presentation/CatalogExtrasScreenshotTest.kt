package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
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

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class CatalogExtrasScreenshotTest {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    private val theme = ScreenshotTheme.LIGHT_EN

    @Before
    fun applyTheme() = RuntimeEnvironment.setQualifiers(theme.qualifiers)

    @Test
    @Config(qualifiers = "+land")
    fun landscapeShowsOnlyTheGridAcrossTheWidth() {
        compose.setContent {
            ShelfTheme {
                CatalogListDetail(
                    catalogState = CatalogPreviewData.products(theme.locale),
                    products = staticPages(CatalogPreviewData.items(theme.locale)),
                    detailState = ProductDetailUiState.Loading,
                    onAction = {},
                    onShowProduct = {},
                )
            }
        }
        compose.captureScreen("catalog_list_phone_landscape_${theme.suffix}")
    }

    @Test
    @Config(qualifiers = "+land")
    fun detailInLandscapePutsThePhotoBesideTheText() {
        compose.setContent {
            ShelfTheme { ProductDetailScreen(CatalogPreviewData.detail(theme.locale), showBack = true, onBack = {}) }
        }
        compose.captureScreen("product_detail_phone_landscape_${theme.suffix}")
    }

    @Test
    fun catalogListAtDoubleFontSize() {
        RuntimeEnvironment.setFontScale(2f)
        compose.setContent {
            ShelfTheme {
                CatalogScreen(
                    state = CatalogPreviewData.products(theme.locale),
                    products = staticPages(CatalogPreviewData.items(theme.locale)),
                    onAction = {},
                    onProductClick = {},
                )
            }
        }
        compose.captureScreen("catalog_list_phone_font_200_${theme.suffix}")
    }

    @Test
    fun productDetailAtDoubleFontSize() {
        RuntimeEnvironment.setFontScale(2f)
        compose.setContent {
            ShelfTheme { ProductDetailScreen(CatalogPreviewData.detail(theme.locale), showBack = true, onBack = {}) }
        }
        compose.captureScreen("product_detail_phone_font_200_${theme.suffix}")
    }
}
