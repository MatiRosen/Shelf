package com.rosenlabs.shelf.feature.cart.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Connects the cart screen to its ViewModel, and tells it the app's language so amounts follow a change. */
@Composable
fun CartRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: CartViewModel = hiltViewModel()) {
    val locale = LocalConfiguration.current.locales[0]
    LaunchedEffect(locale) { viewModel.onLocaleChanged(locale) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CartScreen(state, viewModel::onAction, onBack, modifier)
}
