package com.rosenlabs.shelf

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.rosenlabs.shelf.feature.catalog.presentation.Catalog
import com.rosenlabs.shelf.feature.catalog.presentation.catalogDestination

/** The app's navigation graph. It opens on the catalog. */
@Composable
fun ShelfNavHost(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Catalog, modifier = modifier) {
        catalogDestination()
    }
}
