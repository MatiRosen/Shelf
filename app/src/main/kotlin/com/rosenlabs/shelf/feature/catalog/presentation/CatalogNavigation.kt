// The route and the NavGraphBuilder extension that registers it live together, one file per destination.
@file:Suppress("MatchingDeclarationName")

package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** The catalog destination: the product list, with the detail beside it on wide windows. */
@Serializable
data object Catalog

fun NavGraphBuilder.catalogDestination() {
    composable<Catalog> { CatalogRoute() }
}
