// The route and the NavGraphBuilder extension that registers it live together, one file per destination.
@file:Suppress("MatchingDeclarationName")

package com.rosenlabs.shelf.feature.cart.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** The cart destination, full screen on every window size. */
@Serializable
data object Cart

fun NavGraphBuilder.cartDestination(onBack: () -> Unit) {
    composable<Cart> { CartRoute(onBack = onBack) }
}
