package com.rosenlabs.shelf

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.rosenlabs.shelf.feature.cart.presentation.Cart
import com.rosenlabs.shelf.feature.cart.presentation.cartDestination
import com.rosenlabs.shelf.feature.cart.presentation.controls.CardCartControlRoute
import com.rosenlabs.shelf.feature.cart.presentation.controls.CartButtonRoute
import com.rosenlabs.shelf.feature.cart.presentation.controls.ProductCartControlRoute
import com.rosenlabs.shelf.feature.catalog.presentation.Catalog
import com.rosenlabs.shelf.feature.catalog.presentation.CatalogCartSlots
import com.rosenlabs.shelf.feature.catalog.presentation.catalogDestination

/**
 * The app's navigation graph. It opens on the catalog, and fills the catalog's slots with the cart's controls: the
 * shell is the one place that knows both features.
 */
@Composable
fun ShelfNavHost(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = Catalog,
        modifier = modifier,
        // Screens switch at once: the default 700 ms cross-fade showed the cart and the catalog over each other, and
        // during a back gesture the default shrank the cart to 70%.
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
        predictivePopEnterTransition = { EnterTransition.None },
        predictivePopExitTransition = { ExitTransition.None },
    ) {
        catalogDestination(
            cartSlots = CatalogCartSlots(
                topBarAction = {
                    CartButtonRoute(onClick = { navController.navigate(Cart) { launchSingleTop = true } })
                },
                cardControl = { productId, title -> CardCartControlRoute(productId, title) },
                detailControl = { productId -> ProductCartControlRoute(productId) },
            ),
        )
        cartDestination(onBack = { navController.popBackStack() })
    }
}
