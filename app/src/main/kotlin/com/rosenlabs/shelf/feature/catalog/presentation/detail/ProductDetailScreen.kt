package com.rosenlabs.shelf.feature.catalog.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass.Companion.HEIGHT_DP_MEDIUM_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import coil3.compose.AsyncImage
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.component.FullScreenMessage
import com.rosenlabs.shelf.core.designsystem.component.LoadingMessage
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogPreviewData
import com.rosenlabs.shelf.feature.catalog.presentation.text
import java.util.Locale

/**
 * One product: its photo, title, price in pesos, category, rating and description. [showBack] is true when the
 * detail covers the list (narrow windows); beside the list there is nothing to go back to.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    state: ProductDetailUiState,
    showBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    cartControl: @Composable (productId: Int) -> Unit = {},
) {
    Scaffold(
        modifier = modifier.testTag(ProductDetailTestTags.SCREEN),
        topBar = {
            if (showBack) {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        IconButton(onClick = onBack, Modifier.testTag(ProductDetailTestTags.BACK_BUTTON)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.product_detail_back),
                            )
                        }
                    },
                )
            }
        },
    ) { padding ->
        val bodyModifier = Modifier.padding(padding).fillMaxSize()
        when (state) {
            ProductDetailUiState.Loading -> LoadingMessage(
                text = stringResource(R.string.product_detail_loading),
                modifier = bodyModifier.testTag(ProductDetailTestTags.LOADING),
            )
            ProductDetailUiState.NotFound -> FullScreenMessage(
                text = stringResource(R.string.product_detail_not_found),
                modifier = bodyModifier.testTag(ProductDetailTestTags.NOT_FOUND),
                iconRes = R.drawable.ic_error,
                isAlert = true,
            )
            is ProductDetailUiState.Content -> ProductDetailContent(state.product, cartControl, bodyModifier)
        }
    }
}

/**
 * The photo above the text, all scrolling together; on a phone in landscape ([isWideButShort]) the photo sits on the
 * left and the text scrolls beside it, so the title and the price show without scrolling.
 */
@Composable
private fun ProductDetailContent(
    product: ProductDetail,
    cartControl: @Composable (productId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isWideButShort()) {
        Row(
            modifier = modifier.padding(16.dp).testTag(ProductDetailTestTags.CONTENT),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProductPhoto(product.imageUrl, Modifier.weight(PHOTO_WIDTH_WEIGHT).fillMaxHeight())
            ProductFacts(
                product = product,
                cartControl = cartControl,
                modifier = Modifier.weight(FACTS_WIDTH_WEIGHT).verticalScroll(rememberScrollState()),
            )
        }
    } else {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag(ProductDetailTestTags.CONTENT),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProductPhoto(product.imageUrl, Modifier.fillMaxWidth().height(280.dp))
            ProductFacts(product, cartControl)
        }
    }
}

/**
 * A window at least 600 dp wide and under 480 dp tall: a phone in landscape. Stacked, its 280 dp photo leaves the
 * title cut and the price below the fold. A small phone in portrait is short too, but narrow: it stays stacked.
 */
@Composable
private fun isWideButShort(): Boolean {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    return windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND) &&
        !windowSizeClass.isHeightAtLeastBreakpoint(HEIGHT_DP_MEDIUM_LOWER_BOUND)
}

/** The product's photo on white, whole: FakeStore's photos have different shapes. Decorative for TalkBack. */
@Composable
private fun ProductPhoto(imageUrl: String, modifier: Modifier = Modifier) {
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        modifier = modifier
            .testTag(ProductDetailTestTags.PHOTO)
            .clip(MaterialTheme.shapes.large)
            .background(Color.White)
            .padding(16.dp),
        placeholder = painterResource(R.drawable.ic_image),
        error = painterResource(R.drawable.ic_image),
        contentScale = ContentScale.Fit,
    )
}

/** Title, price, the cart's control, category, rating and description, one under the other. */
@Composable
private fun ProductFacts(
    product: ProductDetail,
    cartControl: @Composable (productId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = product.title,
            modifier = Modifier.semantics { heading() }.testTag(ProductDetailTestTags.TITLE),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = product.priceText,
            modifier = Modifier.testTag(ProductDetailTestTags.PRICE),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        cartControl(product.id)
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = product.category.text(),
                modifier = Modifier
                    .testTag(ProductDetailTestTags.CATEGORY)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        RatingRow(product.ratingText, product.ratingCount, Modifier.testTag(ProductDetailTestTags.RATING))
        Text(
            text = stringResource(R.string.product_detail_description),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = product.description,
            modifier = Modifier.testTag(ProductDetailTestTags.DESCRIPTION),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

// Side by side, the photo takes two fifths of the width and the text the rest.
private const val PHOTO_WIDTH_WEIGHT = 2f
private const val FACTS_WIDTH_WEIGHT = 3f

/** "★ 3.9 out of 5   120 ratings", read by TalkBack as one node. */
@Composable
private fun RatingRow(ratingText: String, ratingCount: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_star), contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
        Text(stringResource(R.string.product_detail_rating, ratingText), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = pluralStringResource(R.plurals.product_detail_rating_count, ratingCount, ratingCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@PreviewLightDark
@Composable
private fun ProductDetailPreview() {
    ShelfTheme { ProductDetailScreen(CatalogPreviewData.detail(Locale.US), showBack = true, onBack = {}) }
}

@Preview(locale = "es")
@Composable
private fun ProductDetailSpanishPreview() {
    ShelfTheme {
        ProductDetailScreen(CatalogPreviewData.detail(Locale.forLanguageTag("es-AR")), showBack = true, onBack = {})
    }
}

@Preview
@Composable
private fun ProductNotFoundPreview() {
    ShelfTheme { ProductDetailScreen(ProductDetailUiState.NotFound, showBack = true, onBack = {}) }
}
