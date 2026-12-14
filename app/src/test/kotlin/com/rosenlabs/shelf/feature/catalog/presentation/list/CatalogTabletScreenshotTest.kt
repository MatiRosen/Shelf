package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.core.testing.FakeImagesRule
import com.rosenlabs.shelf.core.testing.ScreenshotTheme
import com.rosenlabs.shelf.core.testing.captureScreen
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogListDetail
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import com.rosenlabs.shelf.feature.catalog.presentation.cartSlotsSample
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
@Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
class CatalogTabletScreenshotTest(private val theme: ScreenshotTheme) {

    @get:Rule
    val images = FakeImagesRule()

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun applyTheme() = RuntimeEnvironment.setQualifiers(theme.qualifiers)

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Test
    fun listAndDetail() {
        compose.setContent {
            ShelfTheme {
                CatalogListDetail(
                    catalogState = CatalogPreviewData.products(theme.locale),
                    products = staticPages(CatalogPreviewData.items(theme.locale)),
                    detailState = CatalogPreviewData.detail(theme.locale),
                    onAction = {},
                    onShowProduct = {},
                    cartSlots = cartSlotsSample(quantities = emptyMap()),
                    navigator = rememberListDetailPaneScaffoldNavigator(
                        initialDestinationHistory = listOf<ThreePaneScaffoldDestinationItem<Int>>(
                            ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.List),
                            ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.Detail, 1),
                        ),
                    ),
                )
            }
        }
        compose.captureScreen("catalog_list_detail_tablet_${theme.suffix}")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = ScreenshotTheme.entries.map { arrayOf<Any>(it) }
    }
}
