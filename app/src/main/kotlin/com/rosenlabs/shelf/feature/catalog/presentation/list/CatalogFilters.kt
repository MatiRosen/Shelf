package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.feature.catalog.domain.model.ProductSort
import com.rosenlabs.shelf.feature.catalog.presentation.text

/** The search field. Searching runs as the user types; the keyboard's search key only closes the keyboard. */
@Composable
internal fun SearchField(query: String, onSearchChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onSearchChange,
        modifier = modifier.fillMaxWidth().testTag(CatalogTestTags.SEARCH_FIELD),
        label = { Text(stringResource(R.string.catalog_search_label)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onSearchChange("") }, Modifier.testTag(CatalogTestTags.SEARCH_CLEAR)) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.catalog_search_clear))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
    )
}

/** Single-select category chips, "All" first. */
@Composable
internal fun CategoryChips(
    chips: List<CategoryChip>,
    isAllSelected: Boolean,
    onCategorySelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier.testTag(CatalogTestTags.CATEGORY_CHIPS), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "all") {
            CategoryFilterChip(
                label = stringResource(R.string.catalog_category_all),
                isSelected = isAllSelected,
                onClick = { onCategorySelect(null) },
                modifier = Modifier.testTag(CatalogTestTags.CATEGORY_ALL),
            )
        }
        items(chips, key = { it.slug }) { chip ->
            CategoryFilterChip(
                label = chip.label.text(),
                isSelected = chip.isSelected,
                onClick = { onCategorySelect(chip.slug) },
                modifier = Modifier.testTag(CatalogTestTags.category(chip.slug)),
            )
        }
    }
}

@Composable
private fun CategoryFilterChip(label: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(label) },
        modifier = modifier,
        leadingIcon = if (isSelected) {
            { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(FilterChipDefaults.IconSize)) }
        } else {
            null
        },
    )
}

/** The sort button and its menu. The current order is checked and marked selected for TalkBack. */
@Composable
internal fun SortMenu(sort: ProductSort, onSortSelect: (ProductSort) -> Unit, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded = true }, Modifier.testTag(CatalogTestTags.SORT_BUTTON)) {
            Icon(painterResource(R.drawable.ic_sort), contentDescription = stringResource(R.string.catalog_sort))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ProductSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        expanded = false
                        onSortSelect(option)
                    },
                    modifier = Modifier
                        .testTag(CatalogTestTags.sort(option))
                        .semantics { selected = option == sort },
                    leadingIcon = {
                        if (option == sort) Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                    },
                )
            }
        }
    }
}

@get:StringRes
private val ProductSort.label: Int
    get() = when (this) {
        ProductSort.TITLE_ASCENDING -> R.string.catalog_sort_title_ascending
        ProductSort.TITLE_DESCENDING -> R.string.catalog_sort_title_descending
        ProductSort.PRICE_ASCENDING -> R.string.catalog_sort_price_ascending
        ProductSort.PRICE_DESCENDING -> R.string.catalog_sort_price_descending
    }
