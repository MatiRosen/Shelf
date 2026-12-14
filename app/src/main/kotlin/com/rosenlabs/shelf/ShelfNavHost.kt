package com.rosenlabs.shelf

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.rosenlabs.shelf.feature.cart.presentation.AddToCartButtonRoute
import com.rosenlabs.shelf.feature.cart.presentation.Cart
import com.rosenlabs.shelf.feature.cart.presentation.CartButtonRoute
import com.rosenlabs.shelf.feature.cart.presentation.ProductCartControlRoute
import com.rosenlabs.shelf.feature.cart.presentation.cartDestination
import com.rosenlabs.shelf.feature.catalog.presentation.Catalog
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogCartSlots
import com.rosenlabs.shelf.feature.catalog.presentation.catalogDestination

/**
 * The app's navigation graph. It opens on the catalog, and fills the catalog's slots with the cart's controls: the
 * shell is the one place that knows both features.
 */
@Composable
fun ShelfNavHost(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Catalog, modifier = modifier) {
        catalogDestination(
            cartSlots = CatalogCartSlots(
                topBarAction = {
                    CartButtonRoute(onClick = { navController.navigate(Cart) { launchSingleTop = true } })
                },
                cardControl = { productId -> AddToCartButtonRoute(productId) },
                detailControl = { productId -> ProductCartControlRoute(productId) },
            ),
        )
        cartDestination(onBack = { navController.popBackStack() })
    }
}
