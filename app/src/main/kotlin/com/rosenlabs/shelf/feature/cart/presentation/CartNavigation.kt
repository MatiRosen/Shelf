// The route and the NavGraphBuilder extension that registers it live together, one file per destination.
@file:Suppress("MatchingDeclarationName")

package com.rosenlabs.shelf.feature.cart.presentation

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rosenlabs.shelf.feature.cart.presentation.screen.CartRoute
import kotlinx.serialization.Serializable

/** The cart destination, full screen on every window size. */
@Serializable
data object Cart

/**
 * Registers the cart. [onBack] runs only while the cart is resumed: a second tap that lands before the screen redraws
 * would pop the catalog too, and leave the app on an empty screen.
 */
fun NavGraphBuilder.cartDestination(onBack: () -> Unit) {
    composable<Cart> { CartRoute(onBack = dropUnlessResumed(block = onBack)) }
}
