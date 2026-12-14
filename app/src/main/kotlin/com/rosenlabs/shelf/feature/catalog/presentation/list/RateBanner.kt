package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rosenlabs.shelf.R
import com.rosenlabs.shelf.feature.catalog.presentation.text

/**
 * Which dollar rate the prices use. A live, fresh rate is one line of text. A rate from the cache after a refresh
 * without connection, or the reference rate, is a banner with a retry.
 */
@Composable
internal fun RateBanner(rateLine: RateLine, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val text = rateLine.text()
    val isOffline = rateLine is RateLine.Live && rateLine.isOffline
    val icon = when {
        rateLine is RateLine.Reference -> R.drawable.ic_info
        isOffline -> R.drawable.ic_cloud_off
        else -> null
    }
    if (icon == null) {
        Text(
            text = text,
            modifier = modifier.fillMaxWidth().testTag(CatalogTestTags.RATE_LINE),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth().testTag(CatalogTestTags.RATE_LINE),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    modifier = if (isOffline) Modifier.testTag(CatalogTestTags.RATE_OFFLINE_ICON) else Modifier,
                )
                Spacer(Modifier.width(12.dp))
                Text(text, Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRetry, Modifier.testTag(CatalogTestTags.RATE_RETRY_BUTTON)) {
                    Text(stringResource(R.string.catalog_retry))
                }
            }
        }
    }
}

@Composable
private fun RateLine.text(): String = when (this) {
    is RateLine.Live -> stringResource(
        if (isOffline) R.string.catalog_rate_live_offline else R.string.catalog_rate_live,
        rateText,
        provider,
        age.text(),
    )
    is RateLine.Reference -> stringResource(R.string.catalog_rate_reference, rateText)
}

@Composable
private fun Age.text(): String = when (this) {
    is Age.Minutes ->
        if (value == 0) {
            stringResource(R.string.catalog_rate_age_now)
        } else {
            pluralStringResource(R.plurals.catalog_rate_age_minutes, value, value)
        }
    is Age.Hours -> pluralStringResource(R.plurals.catalog_rate_age_hours, value, value)
    is Age.Days -> pluralStringResource(R.plurals.catalog_rate_age_days, value, value)
}
