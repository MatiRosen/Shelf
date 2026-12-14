package com.rosenlabs.shelf.feature.catalog.presentation.detail

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.core.testing.ScreenshotTheme
import com.rosenlabs.shelf.core.testing.captureScreen
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogListDetail
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import com.rosenlabs.shelf.feature.catalog.presentation.cartSlotsSample
import com.rosenlabs.shelf.feature.catalog.presentation.staticPages
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The detail of a product that is in the cart, with its stepper, on a phone (light, Spanish) and a tablet (dark,
 * English). The other detail screenshots show "Add to cart".
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProductDetailInCartScreenshotTest {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun phone() {
        val theme = ScreenshotTheme.LIGHT_ES
        RuntimeEnvironment.setQualifiers(theme.qualifiers)
        compose.setContent {
            ShelfTheme {
                ProductDetailScreen(
                    state = CatalogPreviewData.detail(theme.locale),
                    showBack = true,
                    onBack = {},
                    cartControl = cartSlotsSample().detailControl,
                )
            }
        }
        compose.captureScreen("product_detail_in_cart_phone_${theme.suffix}")
    }

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
    fun tablet() {
        val theme = ScreenshotTheme.DARK_EN
        RuntimeEnvironment.setQualifiers(theme.qualifiers)
        compose.setContent {
            ShelfTheme {
                CatalogListDetail(
                    catalogState = CatalogPreviewData.products(theme.locale),
                    products = staticPages(CatalogPreviewData.items(theme.locale)),
                    detailState = CatalogPreviewData.detail(theme.locale),
                    onAction = {},
                    onShowProduct = {},
                    navigator = rememberListDetailPaneScaffoldNavigator(
                        initialDestinationHistory = listOf<ThreePaneScaffoldDestinationItem<Int>>(
                            ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.List),
                            ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.Detail, 1),
                        ),
                    ),
                    cartSlots = cartSlotsSample(),
                )
            }
        }
        compose.captureScreen("product_detail_in_cart_tablet_${theme.suffix}")
    }
}
