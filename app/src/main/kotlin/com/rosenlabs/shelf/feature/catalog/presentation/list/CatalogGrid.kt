package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import coil3.compose.AsyncImage
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.core.designsystem.component.MessageContent
/**
 * The scrolling part of the catalog: search, chips and rate on top, then the product cards, page by page from
 * [products]. Columns adapt to the width (at least 160 dp each), so phones get two and tablets more.
 */
@Composable
internal fun CatalogGrid(
    state: CatalogUiState,
    products: LazyPagingItems<ProductItem>,
    onAction: (CatalogAction) -> Unit,
    onProductClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedProductId: Int? = null,
    cardCartControl: @Composable (productId: Int, title: String) -> Unit = { _, _ -> },
) {
    // Cards widen as the text grows, so with large text a price gets a whole row instead of breaking in its digits.
    val minCardWidth = MIN_CARD_WIDTH * LocalDensity.current.fontScale.coerceAtLeast(1f)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCardWidth),
        modifier = modifier.testTag(CatalogTestTags.PRODUCT_GRID),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        fullWidthItem(key = "search") {
            SearchField(state.search, onSearchChange = { onAction(CatalogAction.SearchChanged(it)) })
        }
        fullWidthItem(key = "categories") {
            CategoryChips(
                chips = state.categories,
                isAllSelected = state.selectedCategory == null,
                onCategorySelect = { onAction(CatalogAction.CategorySelected(it)) },
            )
        }
        state.rateLine?.let { rateLine ->
            fullWidthItem(key = "rate") { RateBanner(rateLine, onRetry = { onAction(CatalogAction.Refresh) }) }
        }
        when (state.body) {
            CatalogBody.Products -> items(
                count = products.itemCount,
                key = products.itemKey { it.id },
                contentType = products.itemContentType { PRODUCT_CONTENT_TYPE },
            ) { index ->
                val item = products[index]
                if (item == null) {
                    ProductCardPlaceholder()
                } else {
                    ProductCard(
                        item = item,
                        isSelected = item.id == selectedProductId,
                        onClick = { onProductClick(item.id) },
                        cartControl = { cardCartControl(item.id, item.title) },
                    )
                }
            }
            else -> fullWidthItem(key = "no_results") {
                MessageContent(
                    text = stringResource(R.string.catalog_no_results),
                    modifier = Modifier.fillMaxWidth().testTag(CatalogTestTags.NO_RESULTS),
                    iconRes = R.drawable.ic_search,
                ) {
                    OutlinedButton(
                        onClick = { onAction(CatalogAction.ClearFilters) },
                        modifier = Modifier.testTag(CatalogTestTags.CLEAR_FILTERS_BUTTON),
                    ) {
                        Text(stringResource(R.string.catalog_clear_filters))
                    }
                }
            }
        }
    }
}

/**
 * Photo, title and price, then [cartControl], the cart's row under the price: as wide as the card and 48 dp tall,
 * which a placeholder card reserves too, so the grid keeps its rows. One TalkBack node reads the title and the price;
 * the photo is decorative, and a clickable control keeps its own node. On wide screens the product open in the
 * detail pane is highlighted and marked selected.
 */
@Composable
internal fun ProductCard(
    item: ProductItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cartControl: @Composable () -> Unit = {},
) {
    val openLabel = stringResource(R.string.catalog_open_product)
    Card(
        modifier = modifier
            .testTag(CatalogTestTags.productItem(item.id))
            .clip(CardDefaults.shape)
            .then(if (isSelected) Modifier.semantics { selected = true } else Modifier)
            .clickable(onClickLabel = openLabel, onClick = onClick),
        colors = if (isSelected) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        AsyncImage(
            model = item.imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(Color.White).padding(12.dp),
            placeholder = painterResource(R.drawable.ic_image),
            error = painterResource(R.drawable.ic_image),
            contentScale = ContentScale.Fit,
        )
        Column(Modifier.padding(12.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.priceText,
                modifier = Modifier.padding(top = 4.dp).testTag(CatalogTestTags.productPrice(item.id)),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Box(
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = CART_CONTROL_HEIGHT),
                contentAlignment = Alignment.Center,
            ) {
                cartControl()
            }
        }
    }
}

/**
 * The place of a product whose page has not loaded yet: an empty card of the same size, so nothing moves when the page
 * arrives. TalkBack skips it.
 */
@Composable
private fun ProductCardPlaceholder(modifier: Modifier = Modifier) {
    Card(modifier.clearAndSetSemantics {}) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f))
        Column(Modifier.padding(12.dp)) {
            Text(text = "", style = MaterialTheme.typography.titleSmall, minLines = 2)
            Text(text = "", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.padding(top = 8.dp).height(CART_CONTROL_HEIGHT))
        }
    }
}

private val MIN_CARD_WIDTH = 160.dp

/**
 * The cart's row under a card's price: a touch target's height, so a card is as tall with "Add" as with the stepper,
 * and a placeholder as tall as a card.
 */
private val CART_CONTROL_HEIGHT = 48.dp

private const val PRODUCT_CONTENT_TYPE = "product"

private fun LazyGridScope.fullWidthItem(key: String, content: @Composable LazyGridItemScope.() -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
