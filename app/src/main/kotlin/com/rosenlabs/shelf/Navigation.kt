package com.rosenlabs.shelf

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rosenlabs.shelf.ui.main.MainScreen

@Composable
fun MainNavigation() {
  val navController = rememberNavController()

  NavHost(navController = navController, startDestination = Main) {
    composable<Main> { MainScreen() }
  }
}
