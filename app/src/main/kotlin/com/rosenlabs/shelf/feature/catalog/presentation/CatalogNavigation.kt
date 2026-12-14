// The route and the NavGraphBuilder extension that registers it live together, one file per destination.
@file:Suppress("MatchingDeclarationName")

package com.rosenlabs.shelf.feature.catalog.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogRoute
import kotlinx.serialization.Serializable

/** The catalog destination: the product list, with the detail beside it on wide windows. */
@Serializable
data object Catalog

/** Registers the catalog, with [cartSlots] filled by the app shell. */
fun NavGraphBuilder.catalogDestination(cartSlots: CatalogCartSlots = CatalogCartSlots()) {
    composable<Catalog> { CatalogRoute(cartSlots = cartSlots) }
}
